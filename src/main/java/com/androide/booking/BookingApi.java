package com.androide.booking;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BookingApi {
    private final NamedParameterJdbcTemplate db;
    private final PasswordEncoder passwords;
    private final String seedPassword;
    public BookingApi(NamedParameterJdbcTemplate db, PasswordEncoder passwords,
                      @Value("${APP_SEED_PASSWORD:}") String seedPassword) {
        this.db = db; this.passwords = passwords; this.seedPassword = seedPassword;
    }

    @PostConstruct void seed() {
        db.getJdbcTemplate().update("INSERT INTO categories(name,description) VALUES ('Plumbing','Repairs and installations'),('Electrical','Wiring and appliance repairs'),('Cleaning','Home and office cleaning'),('Tutoring','One-to-one lessons') ON CONFLICT(name) DO NOTHING");
        if (seedPassword.isBlank()) return;
        createDemo("admin@local.test", "Demo Admin", "ADMIN");
        createDemo("provider@local.test", "Demo Provider", "PROVIDER");
        createDemo("customer@local.test", "Demo Customer", "CUSTOMER");
        Long provider = db.queryForObject("SELECT id FROM app_users WHERE email='provider@local.test'", Map.of(), Long.class);
        db.getJdbcTemplate().update("INSERT INTO provider_profiles(user_id,description,hourly_rate,availability,contact) VALUES (?,'Local service professional',25,'Weekdays 9:00–17:00','Contact after booking') ON CONFLICT(user_id) DO NOTHING", provider);
        Integer count = db.queryForObject("SELECT count(*) FROM services", Map.of(), Integer.class);
        if (count != null && count == 0) db.getJdbcTemplate().update("INSERT INTO services(provider_id,category_id,title,description,price) SELECT ?,id,'Home repair visit','Reliable help with common household repairs.',35 FROM categories WHERE name='Plumbing'", provider);
    }
    private void createDemo(String email, String name, String role) {
        db.update("INSERT INTO app_users(name,email,password_hash,role) VALUES (:n,:e,:p,:r) ON CONFLICT(email) DO NOTHING",
                Map.of("n", name, "e", email, "p", passwords.encode(seedPassword), "r", role));
    }

    @PostMapping("/auth/register") Map<String,Object> register(@RequestBody Map<String,Object> b) {
        String name = required(b,"name",120), email = required(b,"email",254).toLowerCase(Locale.ROOT), pass = required(b,"password",100);
        try { db.update("INSERT INTO app_users(name,email,password_hash,role,phone) VALUES (:n,:e,:p,'CUSTOMER',:phone)",
                new MapSqlParameterSource().addValue("n",name).addValue("e",email).addValue("p",passwords.encode(pass)).addValue("phone",str(b,"phone",""))); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already registered"); }
        return login(Map.of("email",email,"password",pass));
    }
    @PostMapping("/auth/login") Map<String,Object> login(@RequestBody Map<String,Object> b) {
        String email=required(b,"email",254).toLowerCase(Locale.ROOT), pass=required(b,"password",100);
        List<Map<String,Object>> rows=db.query("SELECT id,name,email,password_hash,role,active FROM app_users WHERE email=:e",Map.of("e",email),this::userRow);
        if(rows.isEmpty() || !Boolean.TRUE.equals(rows.get(0).get("active")) || !passwords.matches(pass,(String)rows.get(0).get("password_hash"))) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email or password is incorrect");
        Map<String,Object> user=rows.get(0); user.remove("password_hash"); String token=UUID.randomUUID().toString()+UUID.randomUUID();
        db.update("INSERT INTO sessions(token,user_id,expires_at) VALUES (:t,:u,now()+interval '30 days')",Map.of("t",token,"u",user.get("id")));
        return Map.of("token",token,"user",user);
    }
    @PostMapping("/auth/logout") Map<String,Object> logout(HttpServletRequest r) { User u=auth(r); db.update("DELETE FROM sessions WHERE token=:t",Map.of("t",token(r))); return Map.of("ok",true); }
    @GetMapping("/me") Map<String,Object> me(HttpServletRequest r) { User u=auth(r); return one("SELECT id,name,email,role,active,phone FROM app_users WHERE id=:id",Map.of("id",u.id)); }

    @GetMapping("/categories") List<Map<String,Object>> categories() { return list("SELECT id,name,description,active FROM categories WHERE active=true ORDER BY name",Map.of()); }
    @PostMapping("/admin/categories") Map<String,Object> addCategory(@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN");
        db.update("INSERT INTO categories(name,description) VALUES(:n,:d)",Map.of("n",required(b,"name",80),"d",str(b,"description",""))); return one("SELECT * FROM categories WHERE id=currval(pg_get_serial_sequence('categories','id'))",Map.of()); }
    @PutMapping("/admin/categories/{id}") Map<String,Object> editCategory(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN");
        db.update("UPDATE categories SET name=:n,description=:d,active=:a WHERE id=:id",new MapSqlParameterSource().addValue("n",required(b,"name",80)).addValue("d",str(b,"description","")).addValue("a",bool(b,"active",true)).addValue("id",id)); return one("SELECT * FROM categories WHERE id=:id",Map.of("id",id)); }
    @DeleteMapping("/admin/categories/{id}") Map<String,Object> removeCategory(@PathVariable long id,HttpServletRequest r) { role(r,"ADMIN"); db.update("UPDATE categories SET active=false WHERE id=:id",Map.of("id",id)); return Map.of("ok",true); }

    @GetMapping("/services") List<Map<String,Object>> services(@RequestParam(required=false) String q,@RequestParam(required=false) Long categoryId) {
        StringBuilder sql = new StringBuilder("SELECT s.id,s.title,s.description,s.price,s.category_id,c.name category,s.provider_id,u.name provider,coalesce(avg(r.rating),0) rating,count(r.id) review_count FROM services s JOIN categories c ON c.id=s.category_id JOIN app_users u ON u.id=s.provider_id LEFT JOIN reviews r ON r.provider_id=u.id WHERE s.active=true AND c.active=true");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (q != null && !q.isBlank()) {
            sql.append(" AND lower(s.title||' '||s.description||' '||u.name) LIKE lower(:q)");
            params.addValue("q", "%" + q.trim() + "%");
        }
        if (categoryId != null) {
            sql.append(" AND c.id=:cid");
            params.addValue("cid", categoryId);
        }
        sql.append(" GROUP BY s.id,c.name,u.name ORDER BY s.created_at DESC");
        return list(sql.toString(), params);
    }
    @GetMapping("/services/{id}") Map<String,Object> service(@PathVariable long id) { return one("SELECT s.id,s.title,s.description,s.price,s.category_id,c.name category,s.provider_id,u.name provider,coalesce(avg(r.rating),0) rating,count(r.id) review_count FROM services s JOIN categories c ON c.id=s.category_id JOIN app_users u ON u.id=s.provider_id LEFT JOIN reviews r ON r.provider_id=u.id WHERE s.id=:id AND s.active=true GROUP BY s.id,c.name,u.name",Map.of("id",id)); }
    @PostMapping("/provider/services") Map<String,Object> addService(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER");
        ensureCategory(num(b,"categoryId")); db.update("INSERT INTO services(provider_id,category_id,title,description,price) VALUES(:p,:c,:t,:d,:price)",new MapSqlParameterSource().addValue("p",u.id).addValue("c",num(b,"categoryId")).addValue("t",required(b,"title",140)).addValue("d",required(b,"description",1500)).addValue("price",money(b,"price")));
        return one("SELECT * FROM services WHERE id=currval(pg_get_serial_sequence('services','id'))",Map.of()); }
    @PutMapping("/provider/services/{id}") Map<String,Object> editService(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER");
        db.update("UPDATE services SET category_id=:c,title=:t,description=:d,price=:price,active=:active WHERE id=:id AND provider_id=:p",new MapSqlParameterSource().addValue("c",num(b,"categoryId")).addValue("t",required(b,"title",140)).addValue("d",required(b,"description",1500)).addValue("price",money(b,"price")).addValue("active",bool(b,"active",true)).addValue("id",id).addValue("p",u.id)); return ownedService(id,u.id); }
    @DeleteMapping("/provider/services/{id}") Map<String,Object> deleteService(@PathVariable long id,HttpServletRequest r) { User u=role(r,"PROVIDER"); db.update("UPDATE services SET active=false WHERE id=:id AND provider_id=:p",Map.of("id",id,"p",u.id)); return Map.of("ok",true); }
    @GetMapping("/provider/profile") Map<String,Object> profile(HttpServletRequest r) { User u=role(r,"PROVIDER"); return one("SELECT u.id,u.name,u.email,u.phone,p.description,p.hourly_rate,p.availability,p.contact FROM app_users u JOIN provider_profiles p ON p.user_id=u.id WHERE u.id=:id",Map.of("id",u.id)); }
    @PutMapping("/provider/profile") Map<String,Object> saveProfile(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER"); db.update("INSERT INTO provider_profiles(user_id,description,hourly_rate,availability,contact) VALUES(:id,:d,:rate,:a,:c) ON CONFLICT(user_id) DO UPDATE SET description=:d,hourly_rate=:rate,availability=:a,contact=:c",new MapSqlParameterSource().addValue("id",u.id).addValue("d",str(b,"description","")).addValue("rate",money(b,"hourlyRate")).addValue("a",str(b,"availability","")).addValue("c",str(b,"contact",""))); return profile(r); }

    @PostMapping("/bookings") Map<String,Object> book(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"CUSTOMER"); long sid=num(b,"serviceId");
        ensureActiveService(sid); db.update("INSERT INTO bookings(service_id,customer_id,scheduled_at,address,notes) VALUES(:s,:c,:at,:a,:n)",new MapSqlParameterSource().addValue("s",sid).addValue("c",u.id).addValue("at",OffsetDateTime.parse(required(b,"scheduledAt",60))).addValue("a",required(b,"address",400)).addValue("n",str(b,"notes","")));
        Map<String,Object> created=one("SELECT id FROM bookings WHERE id=currval(pg_get_serial_sequence('bookings','id'))",Map.of()); long id=((Number)created.get("id")).longValue(); db.update("INSERT INTO booking_status_history(booking_id,changed_by,status) VALUES(:b,:u,'PENDING')",Map.of("b",id,"u",u.id)); return booking(id); }
    @GetMapping("/bookings") List<Map<String,Object>> bookings(@RequestParam(required=false) String status,@RequestParam(required=false) String date,HttpServletRequest r) { User u=auth(r);
        StringBuilder sql=new StringBuilder("SELECT b.id,b.service_id,s.title service,s.provider_id,p.name provider,b.customer_id,c.name customer,b.scheduled_at,b.address,b.notes,b.status,b.created_at FROM bookings b JOIN services s ON s.id=b.service_id JOIN app_users p ON p.id=s.provider_id JOIN app_users c ON c.id=b.customer_id WHERE true");
        MapSqlParameterSource params=new MapSqlParameterSource();
        if(status!=null && !status.isBlank()) { sql.append(" AND b.status=:status"); params.addValue("status",status.trim().toUpperCase(Locale.ROOT)); }
        if(date!=null && !date.isBlank()) { sql.append(" AND b.scheduled_at::date=cast(:date as date)"); params.addValue("date",date.trim()); }
        if(u.role.equals("CUSTOMER")) { sql.append(" AND b.customer_id=:uid"); params.addValue("uid",u.id); }
        else if(u.role.equals("PROVIDER")) { sql.append(" AND s.provider_id=:uid"); params.addValue("uid",u.id); }
        else if(!u.role.equals("ADMIN")) throw forbidden();
        sql.append(" ORDER BY b.scheduled_at DESC");
        return list(sql.toString(),params); }
    @PatchMapping("/bookings/{id}/status") Map<String,Object> bookingStatus(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER"); String s=required(b,"status",20).toUpperCase(Locale.ROOT);
        if(!Set.of("ACCEPTED","REJECTED","COMPLETED").contains(s)) throw bad("Invalid booking status");
        db.update("UPDATE bookings SET status=:s WHERE id=:id AND status IN ('PENDING','ACCEPTED') AND service_id IN (SELECT id FROM services WHERE provider_id=:p)",Map.of("s",s,"id",id,"p",u.id));
        if(!exists("SELECT 1 FROM bookings WHERE id=:id AND status=:s",Map.of("id",id,"s",s))) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found or cannot be changed");
        db.update("INSERT INTO booking_status_history(booking_id,changed_by,status) VALUES(:b,:u,:s)",Map.of("b",id,"u",u.id,"s",s)); return booking(id); }
    @PostMapping("/bookings/{id}/review") Map<String,Object> review(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"CUSTOMER"); int stars=(int)num(b,"rating"); if(stars<1||stars>5) throw bad("Rating must be from 1 to 5");
        Map<String,Object> row=one("SELECT b.customer_id,b.status,s.provider_id FROM bookings b JOIN services s ON s.id=b.service_id WHERE b.id=:id",Map.of("id",id)); if(!Objects.equals(((Number)row.get("customer_id")).longValue(),u.id) || !"COMPLETED".equals(row.get("status"))) throw forbidden();
        db.update("INSERT INTO reviews(booking_id,customer_id,provider_id,rating,comment) VALUES(:b,:c,:p,:r,:m)",new MapSqlParameterSource().addValue("b",id).addValue("c",u.id).addValue("p",row.get("provider_id")).addValue("r",stars).addValue("m",str(b,"comment",""))); return one("SELECT * FROM reviews WHERE booking_id=:b",Map.of("b",id)); }

    @GetMapping("/admin/users") List<Map<String,Object>> users(HttpServletRequest r) { role(r,"ADMIN"); return list("SELECT id,name,email,role,active,phone,created_at FROM app_users ORDER BY created_at DESC",Map.of()); }
    @PostMapping("/admin/users") Map<String,Object> createUser(@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN"); String role=roleName(required(b,"role",24)); String pass=required(b,"password",100); if(pass.length()<8) throw bad("Password must be at least 8 characters");
        db.update("INSERT INTO app_users(name,email,password_hash,role,phone) VALUES(:n,:e,:p,:r,:phone)",new MapSqlParameterSource().addValue("n",required(b,"name",120)).addValue("e",required(b,"email",254).toLowerCase(Locale.ROOT)).addValue("p",passwords.encode(pass)).addValue("r",role).addValue("phone",str(b,"phone","")));
        Map<String,Object> out=one("SELECT id,name,email,role,active,phone FROM app_users WHERE id=currval(pg_get_serial_sequence('app_users','id'))",Map.of()); if(role.equals("PROVIDER")) db.update("INSERT INTO provider_profiles(user_id) VALUES(:id)",Map.of("id",out.get("id"))); return out; }
    @PatchMapping("/admin/users/{id}") Map<String,Object> updateUser(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User admin=role(r,"ADMIN"); if(id==admin.id && !bool(b,"active",true)) throw bad("You cannot deactivate your own account");
        if(b.containsKey("role")) {
            String nextRole=roleName(String.valueOf(b.get("role")));
            if(id==admin.id && !nextRole.equals("ADMIN")) throw bad("You cannot change your own admin role");
            db.update("UPDATE app_users SET role=:role WHERE id=:id",Map.of("role",nextRole,"id",id));
            if(nextRole.equals("PROVIDER")) db.update("INSERT INTO provider_profiles(user_id) VALUES(:id) ON CONFLICT(user_id) DO NOTHING",Map.of("id",id));
        }
        if(b.containsKey("active")) db.update("UPDATE app_users SET active=:a WHERE id=:id",Map.of("a",bool(b,"active",true),"id",id));
        if(b.containsKey("name")) db.update("UPDATE app_users SET name=:n WHERE id=:id",Map.of("n",required(b,"name",120),"id",id));
        if(b.containsKey("email")) db.update("UPDATE app_users SET email=:e WHERE id=:id",Map.of("e",required(b,"email",254).toLowerCase(Locale.ROOT),"id",id));
        if(b.containsKey("phone")) db.update("UPDATE app_users SET phone=:phone WHERE id=:id",Map.of("phone",str(b,"phone",""),"id",id));
        if(b.containsKey("password")) { String password=required(b,"password",100); if(password.length()<8) throw bad("Password must be at least 8 characters"); db.update("UPDATE app_users SET password_hash=:p WHERE id=:id",Map.of("p",passwords.encode(password),"id",id)); db.update("DELETE FROM sessions WHERE user_id=:id",Map.of("id",id)); }
        return one("SELECT id,name,email,role,active,phone FROM app_users WHERE id=:id",Map.of("id",id)); }
    @GetMapping("/admin/dashboard") Map<String,Object> dashboard(HttpServletRequest r) { role(r,"ADMIN"); return Map.of("users",scalar("SELECT count(*) FROM app_users WHERE active"),"providers",scalar("SELECT count(*) FROM app_users WHERE role='PROVIDER' AND active"),"customers",scalar("SELECT count(*) FROM app_users WHERE role='CUSTOMER' AND active"),"bookings",scalar("SELECT count(*) FROM bookings"),"pending",scalar("SELECT count(*) FROM bookings WHERE status='PENDING'"),"byCategory",list("SELECT c.id,c.name,count(b.id) bookings FROM categories c LEFT JOIN services s ON s.category_id=c.id LEFT JOIN bookings b ON b.service_id=s.id GROUP BY c.id ORDER BY bookings DESC",Map.of()),"topProviders",list("SELECT u.id,u.name,coalesce(round(avg(r.rating)::numeric,1),0) rating,count(r.id) reviews FROM app_users u LEFT JOIN reviews r ON r.provider_id=u.id WHERE u.role='PROVIDER' GROUP BY u.id ORDER BY rating DESC,reviews DESC LIMIT 5",Map.of())); }

    private Map<String,Object> booking(long id) { return one("SELECT b.id,b.service_id,s.title service,s.provider_id,p.name provider,b.customer_id,c.name customer,b.scheduled_at,b.address,b.notes,b.status,b.created_at FROM bookings b JOIN services s ON s.id=b.service_id JOIN app_users p ON p.id=s.provider_id JOIN app_users c ON c.id=b.customer_id WHERE b.id=:id",Map.of("id",id)); }
    private Map<String,Object> ownedService(long id,long uid) { return one("SELECT * FROM services WHERE id=:id AND provider_id=:p",Map.of("id",id,"p",uid)); }
    private void ensureCategory(long id) { if(!exists("SELECT 1 FROM categories WHERE id=:id AND active",Map.of("id",id))) throw bad("Choose an active category"); }
    private void ensureActiveService(long id) { if(!exists("SELECT 1 FROM services WHERE id=:id AND active",Map.of("id",id))) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service unavailable"); }
    private User auth(HttpServletRequest req) { String t=token(req); List<User> u=db.query("SELECT u.id,u.name,u.email,u.role FROM sessions s JOIN app_users u ON u.id=s.user_id WHERE s.token=:t AND s.expires_at>now() AND u.active",Map.of("t",t),(rs,n)->new User(rs.getLong("id"),rs.getString("name"),rs.getString("email"),rs.getString("role"))); if(u.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required"); return u.get(0); }
    private User role(HttpServletRequest r,String role) { User u=auth(r); if(!u.role.equals(role)) throw forbidden(); return u; }
    private String token(HttpServletRequest r) { String h=r.getHeader("Authorization"); if(h==null||!h.startsWith("Bearer ")) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required"); return h.substring(7); }
    private Map<String,Object> one(String q,Map<String,?> p) { try{return db.queryForMap(q,p);} catch(org.springframework.dao.EmptyResultDataAccessException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found");} }
    private Map<String,Object> one(String q,SqlParameterSource p) { try{return db.queryForMap(q,p);} catch(org.springframework.dao.EmptyResultDataAccessException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found");} }
    private List<Map<String,Object>> list(String q,Map<String,?> p) { return db.query(q,p,(rs,n)->row(rs)); }
    private List<Map<String,Object>> list(String q,SqlParameterSource p) { return db.query(q,p,(rs,n)->row(rs)); }
    private Map<String,Object> row(ResultSet rs) throws SQLException { Map<String,Object> m=new LinkedHashMap<>(); var md=rs.getMetaData(); for(int i=1;i<=md.getColumnCount();i++) m.put(md.getColumnLabel(i),rs.getObject(i)); return m; }
    private Map<String,Object> userRow(ResultSet rs,int n) throws SQLException { Map<String,Object> m=row(rs); m.put("password_hash",rs.getString("password_hash")); return m; }
    private boolean exists(String q,Map<String,?> p) { return !db.query(q,p,(rs,n)->1).isEmpty(); }
    private Object scalar(String q) { return db.getJdbcTemplate().queryForObject(q,Long.class); }
    private MapSqlParameterSource params(String status,String date) { return new MapSqlParameterSource().addValue("status",emptyNull(status)).addValue("date",emptyNull(date)); }
    private Object emptyNull(String s) { return s==null||s.isBlank()?null:s; }
    private String required(Map<String,Object>b,String key,int max) { String s=Objects.toString(b.get(key),"").trim(); if(s.isEmpty()||s.length()>max) throw bad("Enter a valid "+key); return s; }
    private String str(Map<String,Object>b,String k,String d) { String s=Objects.toString(b.get(k),d).trim(); if(s.length()>1500) throw bad(k+" is too long"); return s; }
    private long num(Map<String,Object>b,String k) { try{return Long.parseLong(Objects.toString(b.get(k)));}catch(Exception e){throw bad("Enter a valid "+k);} }
    private BigDecimal money(Map<String,Object>b,String k) { try{BigDecimal n=new BigDecimal(Objects.toString(b.get(k))); if(n.signum()<0||n.scale()>2)throw new Exception(); return n;}catch(Exception e){throw bad("Enter a valid non-negative "+k);} }
    private boolean bool(Map<String,Object>b,String k,boolean d) { Object v=b.get(k); return v==null?d:Boolean.parseBoolean(v.toString()); }
    private String roleName(String s) { String r=s.toUpperCase(Locale.ROOT); if(!Set.of("ADMIN","PROVIDER","CUSTOMER").contains(r))throw bad("Role must be ADMIN, PROVIDER, or CUSTOMER"); return r; }
    private ResponseStatusException bad(String s) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,s); }
    private ResponseStatusException forbidden() { return new ResponseStatusException(HttpStatus.FORBIDDEN,"You do not have access to this record"); }
    private record User(long id,String name,String email,String role) {}
}
