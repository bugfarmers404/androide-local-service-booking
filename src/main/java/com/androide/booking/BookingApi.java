package com.androide.booking;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BookingApi {
    private final NamedParameterJdbcTemplate db;
    private final PasswordEncoder passwords;
    private final JwtTokenService jwtTokens;
    public BookingApi(NamedParameterJdbcTemplate db, PasswordEncoder passwords, JwtTokenService jwtTokens) {
        this.db = db; this.passwords = passwords; this.jwtTokens = jwtTokens;
    }

    @PostMapping("/auth/register") Map<String,Object> register(@RequestBody Map<String,Object> b) {
        String name = required(b,"fullName",120,b.get("name")), email = required(b,"email",254).toLowerCase(Locale.ROOT), pass = password(b);
        if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw bad("Enter a valid email address");
        String username=Objects.toString(b.get("username"),email.substring(0,email.indexOf('@'))).trim().toLowerCase(Locale.ROOT);
        if(!username.matches("[a-z0-9_.-]{3,60}")) throw bad("Username must be 3–60 letters, numbers, dots, dashes, or underscores");
        String role=Objects.toString(b.get("role"),"CUSTOMER").toUpperCase(Locale.ROOT);
        if(!Set.of("CUSTOMER","PROVIDER").contains(role)) throw bad("Choose Customer or Provider");
        long id;
        try {
            db.update("INSERT INTO app_users(name,username,email,password_hash,role,phone) VALUES (:n,:username,:e,:p,:r,:phone)",
                    new MapSqlParameterSource().addValue("n",name).addValue("username",username).addValue("e",email).addValue("p",passwords.encode(pass)).addValue("r",role).addValue("phone",str(b,"phone","")));
            id=((Number)one("SELECT id FROM app_users WHERE username=:u",Map.of("u",username)).get("id")).longValue();
        } catch(org.springframework.dao.DuplicateKeyException e) { throw new ResponseStatusException(HttpStatus.CONFLICT,"Email or username is already registered"); }
        if(role.equals("PROVIDER")) db.update("INSERT INTO provider_profiles(user_id,display_name) VALUES(:id,:name)",Map.of("id",id,"name",name));
        return login(Map.of("login",username,"password",pass));
    }
    @PostMapping("/auth/login") Map<String,Object> login(@RequestBody Map<String,Object> b) {
        String login=Objects.toString(b.get("login"),Objects.toString(b.get("username"),Objects.toString(b.get("email"),""))).trim().toLowerCase(Locale.ROOT), pass=password(b);
        if(login.isBlank()||login.length()>254) throw bad("Enter your username or email");
        List<Map<String,Object>> rows=db.query("SELECT id,name,username,email,password_hash,role,active,phone FROM app_users WHERE lower(email)=:login OR lower(username)=:login",Map.of("login",login),this::userRow);
        if(rows.isEmpty() || !Boolean.TRUE.equals(rows.get(0).get("active")) || !passwords.matches(pass,(String)rows.get(0).get("password_hash"))) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email or password is incorrect");
        Map<String,Object> user=rows.get(0); user.remove("password_hash"); user.put("fullName",user.get("name")); String token=jwtTokens.issue(((Number)user.get("id")).longValue(),user.get("role").toString());
        db.update("INSERT INTO sessions(token,user_id,expires_at) VALUES (:t,:u,now()+(:expiry * interval '1 millisecond'))",Map.of("t",token,"u",user.get("id"),"expiry",jwtTokens.expirationMs()));
        return Map.of("token",token,"user",user);
    }
    @PostMapping("/auth/logout") Map<String,Object> logout(HttpServletRequest r) { auth(r); db.update("DELETE FROM sessions WHERE token=:t",Map.of("t",token(r))); return Map.of("ok",true); }
    @GetMapping({"/me","/auth/me"}) Map<String,Object> me(HttpServletRequest r) { User u=auth(r); return one("SELECT id,name,name fullName,username,email,role,active,phone FROM app_users WHERE id=:id",Map.of("id",u.id)); }
    @PutMapping("/auth/me") Map<String,Object> updateMe(@RequestBody Map<String,Object>b,HttpServletRequest r) {
        User user=auth(r);
        if(!b.containsKey("name")&&!b.containsKey("phone"))throw bad("Provide a profile field to update");
        if(b.containsKey("name"))db.update("UPDATE app_users SET name=:name WHERE id=:id",Map.of("name",required(b,"name",120),"id",user.id));
        if(b.containsKey("phone")){String phone=str(b,"phone","");if(phone.length()>40)throw bad("Phone must be 40 characters or fewer");db.update("UPDATE app_users SET phone=:phone WHERE id=:id",Map.of("phone",phone,"id",user.id));}
        return me(r);
    }

    @GetMapping("/categories") List<Map<String,Object>> categories(HttpServletRequest r) { auth(r); return list("SELECT id,name,description,icon_key,active FROM categories WHERE active=true ORDER BY name",Map.of()); }
    @PreAuthorize("hasRole('ADMIN')") @GetMapping("/admin/categories") List<Map<String,Object>> adminCategories(HttpServletRequest r) { role(r,"ADMIN"); return list("SELECT id,name,description,icon_key,active FROM categories ORDER BY name",Map.of()); }
    @PreAuthorize("hasRole('ADMIN')") @PostMapping({"/admin/categories","/categories"}) Map<String,Object> addCategory(@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN");
        db.update("INSERT INTO categories(name,description,icon_key) VALUES(:n,:d,:icon)",Map.of("n",required(b,"name",80),"d",str(b,"description",""),"icon",required(b,"iconKey",40,"handyman"))); return one("SELECT * FROM categories WHERE id=currval(pg_get_serial_sequence('categories','id'))",Map.of()); }
    @PreAuthorize("hasRole('ADMIN')") @PutMapping({"/admin/categories/{id}","/categories/{id}"}) Map<String,Object> editCategory(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN");
        db.update("UPDATE categories SET name=:n,description=:d,icon_key=:icon,active=:a WHERE id=:id",new MapSqlParameterSource().addValue("n",required(b,"name",80)).addValue("d",str(b,"description","")).addValue("icon",required(b,"iconKey",40,"handyman")).addValue("a",bool(b,"active",true)).addValue("id",id)); return one("SELECT * FROM categories WHERE id=:id",Map.of("id",id)); }
    @PreAuthorize("hasRole('ADMIN')") @DeleteMapping({"/admin/categories/{id}","/categories/{id}"}) Map<String,Object> removeCategory(@PathVariable long id,HttpServletRequest r) { role(r,"ADMIN");
        if(exists("SELECT 1 FROM services WHERE category_id=:id AND active",Map.of("id",id))) throw conflict("This category is in use by active services");
        if(db.update("UPDATE categories SET active=false WHERE id=:id AND active",Map.of("id",id))==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Category not found");
        return Map.of("ok",true); }

    @GetMapping("/services") List<Map<String,Object>> services(@RequestParam(required=false) String q,@RequestParam(required=false) Long categoryId,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,HttpServletRequest r) {
        auth(r); int safePage=Math.max(0,page),safeSize=Math.clamp(size,1,50);
        StringBuilder sql = new StringBuilder("SELECT s.id,s.title,s.description,s.price,s.category_id,c.name category,s.provider_id,u.name provider,pp.city,pp.photo_url,pp.availability_status,coalesce(avg(r.rating),0) rating,count(r.id) review_count FROM services s JOIN categories c ON c.id=s.category_id JOIN app_users u ON u.id=s.provider_id LEFT JOIN provider_profiles pp ON pp.user_id=u.id LEFT JOIN reviews r ON r.provider_id=u.id WHERE s.active=true AND c.active=true AND u.active=true");
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (q != null && !q.isBlank()) {
            sql.append(" AND lower(concat_ws(' ',s.title,s.description,u.name,c.name,pp.description,pp.city)) LIKE lower(:q)");
            params.addValue("q", "%" + q.trim() + "%");
        }
        if (categoryId != null) {
            sql.append(" AND c.id=:cid");
            params.addValue("cid", categoryId);
        }
        sql.append(" GROUP BY s.id,c.name,u.name,pp.city,pp.photo_url,pp.availability_status ORDER BY s.created_at DESC LIMIT :limit OFFSET :offset");
        params.addValue("limit",safeSize).addValue("offset",(long)safePage*safeSize);
        return list(sql.toString(), params);
    }
    @GetMapping("/services/{id}") Map<String,Object> service(@PathVariable long id,HttpServletRequest r) { auth(r); return one("SELECT s.id,s.title,s.description,s.price,s.category_id,c.name category,s.provider_id,u.name provider,pp.city,pp.photo_url,pp.contact,pp.availability_status,coalesce(avg(rv.rating),0) rating,count(rv.id) review_count FROM services s JOIN categories c ON c.id=s.category_id JOIN app_users u ON u.id=s.provider_id LEFT JOIN provider_profiles pp ON pp.user_id=u.id LEFT JOIN reviews rv ON rv.provider_id=u.id WHERE s.id=:id AND s.active=true AND u.active=true GROUP BY s.id,c.name,u.name,pp.city,pp.photo_url,pp.contact,pp.availability_status",Map.of("id",id)); }

    @GetMapping("/providers") Map<String,Object> providers(@RequestParam(required=false) String search,@RequestParam(required=false) Long categoryId,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="rating") String sort,HttpServletRequest r) {
        auth(r); page=Math.max(0,page); size=Math.clamp(size,1,50);
        String from=" FROM provider_profiles p JOIN app_users u ON u.id=p.user_id LEFT JOIN LATERAL (SELECT avg(rating) avg_rating,count(*) review_count FROM reviews WHERE provider_id=p.user_id) rv ON true LEFT JOIN categories c ON c.id=p.category_id";
        StringBuilder where=new StringBuilder(" WHERE u.active=true");
        MapSqlParameterSource args=new MapSqlParameterSource();
        if(search!=null&&!search.isBlank()){where.append(" AND lower(concat_ws(' ',u.name,p.display_name,p.description,p.city,c.name)) LIKE lower(:q)");args.addValue("q","%"+search.trim()+"%");}
        if(categoryId!=null){where.append(" AND p.category_id=:categoryId");args.addValue("categoryId",categoryId);}
        String order=switch(sort.toLowerCase(Locale.ROOT)){case "name"->"lower(coalesce(p.display_name,u.name))";case "price"->"p.hourly_rate";default->"avg_rating DESC";};
        String countSql="SELECT count(*)"+from+where;
        long total=Objects.requireNonNullElse(db.queryForObject(countSql,args,Long.class),0L);
        String sql="SELECT p.user_id id,u.name,p.display_name,u.email,p.description,p.hourly_rate,p.contact,p.city,p.photo_url,p.availability_status,p.category_id,c.name category,coalesce(rv.avg_rating,0) avg_rating,coalesce(rv.review_count,0) review_count"+from+where+" ORDER BY "+order+" LIMIT :limit OFFSET :offset";
        args.addValue("limit",size).addValue("offset",(long)page*size);
        List<Map<String,Object>> content=list(sql,args);
        return Map.of("content",content,"page",page,"size",size,"total",total);
    }
    @GetMapping("/providers/{id}") Map<String,Object> providerDetail(@PathVariable long id,HttpServletRequest r) {
        auth(r);
        Map<String,Object> detail=one("SELECT p.user_id id,u.name,p.display_name,u.email,p.description,p.hourly_rate,p.contact,p.city,p.photo_url,p.availability_status,p.category_id,c.name category,coalesce(avg(rv.rating),0) avg_rating,count(rv.id) review_count FROM provider_profiles p JOIN app_users u ON u.id=p.user_id LEFT JOIN categories c ON c.id=p.category_id LEFT JOIN reviews rv ON rv.provider_id=p.user_id WHERE p.user_id=:id AND u.active=true GROUP BY p.user_id,u.name,u.email,c.name",Map.of("id",id));
        detail.put("reviews",list("SELECT r.id,r.rating,r.comment,r.created_at,u.name customer FROM reviews r JOIN app_users u ON u.id=r.customer_id WHERE r.provider_id=:id ORDER BY r.created_at DESC LIMIT 20",Map.of("id",id)));
        return detail;
    }
    @GetMapping("/providers/{id}/reviews") List<Map<String,Object>> providerReviews(@PathVariable long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,HttpServletRequest r) {
        auth(r); int safePage=Math.max(0,page),safeSize=Math.clamp(size,1,50);
        return list("SELECT r.id,r.booking_id,r.rating,r.comment,r.created_at,u.name customer FROM reviews r JOIN app_users u ON u.id=r.customer_id WHERE r.provider_id=:id ORDER BY r.created_at DESC LIMIT :limit OFFSET :offset",Map.of("id",id,"limit",safeSize,"offset",(long)safePage*safeSize));
    }
    @PostMapping("/provider/services") Map<String,Object> addService(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER");
        ensureCategory(num(b,"categoryId")); db.update("INSERT INTO services(provider_id,category_id,title,description,price) VALUES(:p,:c,:t,:d,:price)",new MapSqlParameterSource().addValue("p",u.id).addValue("c",num(b,"categoryId")).addValue("t",required(b,"title",140)).addValue("d",required(b,"description",1500)).addValue("price",money(b,"price")));
        return one("SELECT * FROM services WHERE id=currval(pg_get_serial_sequence('services','id'))",Map.of()); }
    @PutMapping("/provider/services/{id}") Map<String,Object> editService(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER");
        db.update("UPDATE services SET category_id=:c,title=:t,description=:d,price=:price,active=:active WHERE id=:id AND provider_id=:p",new MapSqlParameterSource().addValue("c",num(b,"categoryId")).addValue("t",required(b,"title",140)).addValue("d",required(b,"description",1500)).addValue("price",money(b,"price")).addValue("active",bool(b,"active",true)).addValue("id",id).addValue("p",u.id)); return ownedService(id,u.id); }
    @DeleteMapping("/provider/services/{id}") Map<String,Object> deleteService(@PathVariable long id,HttpServletRequest r) { User u=role(r,"PROVIDER"); db.update("UPDATE services SET active=false WHERE id=:id AND provider_id=:p",Map.of("id",id,"p",u.id)); return Map.of("ok",true); }
    @GetMapping({"/provider/profile","/providers/me"}) Map<String,Object> profile(HttpServletRequest r) { User u=role(r,"PROVIDER"); return providerProfile(u.id); }
    @PutMapping({"/provider/profile","/providers/me"}) Map<String,Object> saveProfile(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"PROVIDER");
        Long category=b.get("categoryId")==null?null:num(b,"categoryId");
        if(category!=null)ensureCategory(category);
        db.update("UPDATE provider_profiles SET display_name=:name,category_id=coalesce(:category,category_id),description=:d,hourly_rate=:rate,availability=:a,contact=:c,city=:city,photo_url=:photo,availability_status=:status WHERE user_id=:id",
                new MapSqlParameterSource().addValue("id",u.id).addValue("name",required(b,"displayName",120,Objects.toString(b.get("name"),u.name))).addValue("category",category).addValue("d",str(b,"description","")).addValue("rate",money(b,"hourlyRate")).addValue("a",str(b,"availability","")).addValue("c",str(b,"contact",""))
                        .addValue("city",str(b,"city","")).addValue("photo",str(b,"photoUrl","").isBlank()?null:str(b,"photoUrl","")).addValue("status",availability(Objects.toString(b.get("availabilityStatus"),"AVAILABLE"))));
        return providerProfile(u.id);
    }

    @PostMapping("/bookings") @Transactional Map<String,Object> book(@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"CUSTOMER");
        long sid; long providerId;
        if(b.containsKey("serviceId")) {
            sid=num(b,"serviceId"); ensureActiveService(sid);
            Map<String,Object> service=one("SELECT s.id,s.provider_id,p.availability_status,s.price FROM services s JOIN provider_profiles p ON p.user_id=s.provider_id JOIN app_users u ON u.id=s.provider_id WHERE s.id=:id AND s.active AND u.active",Map.of("id",sid));
            providerId=((Number)service.get("provider_id")).longValue();
        } else {
            providerId=num(b,"providerId");
            Map<String,Object> service=one("SELECT s.id,s.provider_id,p.availability_status,s.price FROM services s JOIN provider_profiles p ON p.user_id=s.provider_id JOIN app_users u ON u.id=s.provider_id WHERE s.provider_id=:provider AND s.active AND u.active ORDER BY s.created_at LIMIT 1",Map.of("provider",providerId));
            sid=((Number)service.get("id")).longValue();
        }
        Map<String,Object> profile=providerProfile(providerId);
        if(!"AVAILABLE".equals(profile.get("availability_status"))) throw conflict("This provider is not currently available");
        OffsetDateTime start=scheduledAt(b);
        if(!start.isAfter(OffsetDateTime.now())) throw bad("Choose a date and time in the future");
        BigDecimal hours=duration(b); BigDecimal price=(BigDecimal)one("SELECT price FROM services WHERE id=:id",Map.of("id",sid)).get("price");
        OffsetDateTime end=start.plusNanos(hours.multiply(BigDecimal.valueOf(3_600_000_000_000L)).longValue());
        if(exists("SELECT 1 FROM bookings WHERE provider_profile_id=:provider AND status='ACCEPTED' AND scheduled_at < :end AND scheduled_at + duration_hours * interval '1 hour' > :start",Map.of("provider",providerId,"start",start,"end",end))) throw conflict("The provider already has an accepted booking at that time");
        db.update("INSERT INTO bookings(service_id,customer_id,scheduled_at,address,notes,provider_profile_id,duration_hours,total_price) VALUES(:s,:c,:at,:a,:n,:provider,:hours,:total)",new MapSqlParameterSource().addValue("s",sid).addValue("c",u.id).addValue("at",start).addValue("a",required(b,"address",400)).addValue("n",str(b,"notes","")).addValue("provider",providerId).addValue("hours",hours).addValue("total",price.multiply(hours)));
        Map<String,Object> created=one("SELECT id FROM bookings WHERE id=currval(pg_get_serial_sequence('bookings','id'))",Map.of()); long id=((Number)created.get("id")).longValue(); db.update("INSERT INTO booking_status_history(booking_id,changed_by,status) VALUES(:b,:u,'PENDING')",Map.of("b",id,"u",u.id)); return booking(id); }
    @PostMapping("/bookings/{bookingId}/conversation") @Transactional Map<String,Object> startConversation(@PathVariable long bookingId,HttpServletRequest r) {
        User u=auth(r);
        Map<String,Object> booking=one("SELECT b.customer_id,s.provider_id FROM bookings b JOIN services s ON s.id=b.service_id WHERE b.id=:id",Map.of("id",bookingId));
        long customer=((Number)booking.get("customer_id")).longValue(),provider=((Number)booking.get("provider_id")).longValue();
        if((!u.role.equals("CUSTOMER")&&!u.role.equals("PROVIDER"))||(u.id!=customer&&u.id!=provider)) throw forbidden();
        db.update("INSERT INTO conversations(booking_id) VALUES(:booking) ON CONFLICT(booking_id) DO NOTHING",Map.of("booking",bookingId));
        long conversationId=((Number)one("SELECT id FROM conversations WHERE booking_id=:booking",Map.of("booking",bookingId)).get("id")).longValue();
        return conversationView(conversationId,u.id);
    }
    @GetMapping("/conversations") List<Map<String,Object>> conversations(HttpServletRequest r) {
        User u=auth(r); if(!Set.of("CUSTOMER","PROVIDER").contains(u.role)) throw forbidden();
        return list("SELECT c.id,c.booking_id,b.status,s.title service,CASE WHEN b.customer_id=:uid THEN s.provider_id ELSE b.customer_id END other_user_id,CASE WHEN b.customer_id=:uid THEN coalesce(pp.display_name,p.name) ELSE cu.name END other_name,CASE WHEN b.customer_id=:uid THEN pp.photo_url ELSE NULL END other_photo_url,coalesce(last.body,'') last_message,last.created_at last_message_at,(SELECT count(*) FROM messages unread WHERE unread.conversation_id=c.id AND unread.sender_id<>:uid AND unread.read_at IS NULL) unread_count FROM conversations c JOIN bookings b ON b.id=c.booking_id JOIN services s ON s.id=b.service_id JOIN app_users p ON p.id=s.provider_id JOIN app_users cu ON cu.id=b.customer_id LEFT JOIN provider_profiles pp ON pp.user_id=p.id LEFT JOIN LATERAL (SELECT m.body,m.created_at FROM messages m WHERE m.conversation_id=c.id ORDER BY m.created_at DESC,m.id DESC LIMIT 1) last ON true WHERE b.customer_id=:uid OR s.provider_id=:uid ORDER BY coalesce(last.created_at,c.updated_at) DESC,c.id DESC",Map.of("uid",u.id));
    }
    @GetMapping("/conversations/{id}/messages") @Transactional List<Map<String,Object>> conversationMessages(@PathVariable long id,HttpServletRequest r) {
        User u=auth(r); conversationView(id,u.id);
        db.update("UPDATE messages SET read_at=now() WHERE conversation_id=:conversation AND sender_id<>:uid AND read_at IS NULL",Map.of("conversation",id,"uid",u.id));
        return list("SELECT m.id,m.conversation_id,m.sender_id,u.name sender,m.body,m.created_at,m.read_at FROM messages m JOIN app_users u ON u.id=m.sender_id WHERE m.conversation_id=:conversation ORDER BY m.created_at,m.id",Map.of("conversation",id));
    }
    @PostMapping("/conversations/{id}/messages") @Transactional Map<String,Object> sendConversationMessage(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) {
        User u=auth(r); conversationView(id,u.id); String body=required(b,"body",2000);
        db.update("INSERT INTO messages(conversation_id,sender_id,body) VALUES(:conversation,:sender,:body)",Map.of("conversation",id,"sender",u.id,"body",body));
        db.update("UPDATE conversations SET updated_at=now() WHERE id=:id",Map.of("id",id));
        return one("SELECT m.id,m.conversation_id,m.sender_id,u.name sender,m.body,m.created_at,m.read_at FROM messages m JOIN app_users u ON u.id=m.sender_id WHERE m.id=currval(pg_get_serial_sequence('messages','id'))",Map.of());
    }
    @GetMapping("/bookings") List<Map<String,Object>> bookings(@RequestParam(required=false) String status,@RequestParam(required=false) String date,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size,HttpServletRequest r) { User u=auth(r);
        StringBuilder sql=new StringBuilder("SELECT b.id,b.service_id,s.title service,s.category_id,cat.name category,s.provider_id,p.name provider,b.customer_id,c.name customer,b.scheduled_at,b.address,b.notes,b.status,b.created_at,b.duration_hours,b.total_price,EXISTS(SELECT 1 FROM reviews rv WHERE rv.booking_id=b.id) reviewed FROM bookings b JOIN services s ON s.id=b.service_id JOIN categories cat ON cat.id=s.category_id JOIN app_users p ON p.id=s.provider_id JOIN app_users c ON c.id=b.customer_id WHERE true");
        MapSqlParameterSource params=new MapSqlParameterSource();
        if(status!=null && !status.isBlank()) { sql.append(" AND b.status=:status"); params.addValue("status",status.trim().toUpperCase(Locale.ROOT)); }
        if(date!=null && !date.isBlank()) { sql.append(" AND b.scheduled_at::date=cast(:date as date)"); params.addValue("date",date.trim()); }
        if(u.role.equals("CUSTOMER")) { sql.append(" AND b.customer_id=:uid"); params.addValue("uid",u.id); }
        else if(u.role.equals("PROVIDER")) { sql.append(" AND s.provider_id=:uid"); params.addValue("uid",u.id); }
        else if(!u.role.equals("ADMIN")) throw forbidden();
        int safePage=Math.max(0,page),safeSize=Math.clamp(size,1,100);
        sql.append(" ORDER BY b.scheduled_at DESC LIMIT :limit OFFSET :offset"); params.addValue("limit",safeSize).addValue("offset",(long)safePage*safeSize);
        return list(sql.toString(),params); }
    @GetMapping("/bookings/{id}") Map<String,Object> bookingDetail(@PathVariable long id,HttpServletRequest r) {
        User u=auth(r); Map<String,Object> row=booking(id); long customer=((Number)row.get("customer_id")).longValue(),provider=((Number)row.get("provider_id")).longValue();
        if(!u.role.equals("ADMIN")&&u.id!=customer&&u.id!=provider) throw forbidden();
        row.put("history",list("SELECT status,changed_at,changed_by FROM booking_status_history WHERE booking_id=:id ORDER BY changed_at",Map.of("id",id))); return row;
    }
    @PatchMapping("/bookings/{id}/status") @Transactional Map<String,Object> bookingStatus(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=auth(r); String next=required(b,"status",20).toUpperCase(Locale.ROOT);
        if(!BookingTransitions.isKnownStatus(next)) throw bad("Invalid booking status");
        Map<String,Object> current=one("SELECT b.id,b.customer_id,b.status,b.scheduled_at,s.provider_id FROM bookings b JOIN services s ON s.id=b.service_id WHERE b.id=:id",Map.of("id",id));
        String previous=current.get("status").toString(); long customer=((Number)current.get("customer_id")).longValue(),provider=((Number)current.get("provider_id")).longValue();
        if(u.role.equals("CUSTOMER")&&u.id!=customer)throw forbidden();
        if(u.role.equals("PROVIDER")&&u.id!=provider)throw forbidden();
        if(!Set.of("CUSTOMER","PROVIDER","ADMIN").contains(u.role))throw forbidden();
        boolean acceptedCancellationAllowed=previous.equals("ACCEPTED")&&asOffsetDateTime(current.get("scheduled_at")).isAfter(OffsetDateTime.now().plusHours(24));
        boolean allowed=BookingTransitions.allows(u.role,previous,next,acceptedCancellationAllowed);
        if(!allowed) throw conflict("This booking cannot be changed from "+previous+" to "+next);
        if(next.equals("ACCEPTED")) {
            BigDecimal bookedHours=(BigDecimal)one("SELECT duration_hours FROM bookings WHERE id=:id",Map.of("id",id)).get("duration_hours");
            OffsetDateTime start=asOffsetDateTime(current.get("scheduled_at")),end=start.plusNanos(bookedHours.multiply(BigDecimal.valueOf(3_600_000_000_000L)).longValue());
            if(exists("SELECT 1 FROM bookings b WHERE b.provider_profile_id=:provider AND b.id<>:id AND b.status='ACCEPTED' AND b.scheduled_at < :end AND b.scheduled_at+b.duration_hours*interval '1 hour' > :start",Map.of("provider",provider,"id",id,"start",start,"end",end))) throw conflict("This provider already has an accepted booking at that time");
        }
        db.update("UPDATE bookings SET status=:status,updated_at=now() WHERE id=:id",Map.of("status",next,"id",id));
        db.update("INSERT INTO booking_status_history(booking_id,changed_by,status) VALUES(:b,:u,:s)",Map.of("b",id,"u",u.id,"s",next)); return booking(id); }
    @PostMapping("/bookings/{id}/review") @Transactional Map<String,Object> review(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User u=role(r,"CUSTOMER"); int stars=(int)num(b,"rating"); if(stars<1||stars>5) throw bad("Rating must be from 1 to 5");
        Map<String,Object> row=one("SELECT b.customer_id,b.status,s.provider_id FROM bookings b JOIN services s ON s.id=b.service_id WHERE b.id=:id",Map.of("id",id)); if(!Objects.equals(((Number)row.get("customer_id")).longValue(),u.id) || !"COMPLETED".equals(row.get("status"))) throw forbidden();
        String comment=str(b,"comment",""); if(comment.length()>500) throw bad("Review comments must be 500 characters or fewer");
        try{db.update("INSERT INTO reviews(booking_id,customer_id,provider_id,rating,comment) VALUES(:b,:c,:p,:r,:m)",new MapSqlParameterSource().addValue("b",id).addValue("c",u.id).addValue("p",row.get("provider_id")).addValue("r",stars).addValue("m",comment));}catch(org.springframework.dao.DuplicateKeyException e){throw conflict("This booking already has a review");}
        return one("SELECT * FROM reviews WHERE booking_id=:b",Map.of("b",id)); }

    @PreAuthorize("hasRole('ADMIN')") @GetMapping("/admin/users") List<Map<String,Object>> users(@RequestParam(required=false) String search,@RequestParam(required=false) String role,@RequestParam(required=false) Boolean active,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size,HttpServletRequest r) {
        role(r,"ADMIN"); StringBuilder sql=new StringBuilder("SELECT id,name,username,email,role,active,phone,created_at FROM app_users WHERE true"); MapSqlParameterSource args=new MapSqlParameterSource();
        if(search!=null&&!search.isBlank()){sql.append(" AND lower(concat_ws(' ',name,username,email,phone)) LIKE lower(:q)");args.addValue("q","%"+search.trim()+"%");}
        if(role!=null&&!role.isBlank()){sql.append(" AND role=:role");args.addValue("role",roleName(role));}
        if(active!=null){sql.append(" AND active=:active");args.addValue("active",active);}
        sql.append(" ORDER BY created_at DESC LIMIT :limit OFFSET :offset");args.addValue("limit",Math.clamp(size,1,100)).addValue("offset",(long)Math.max(page,0)*Math.clamp(size,1,100));return list(sql.toString(),args);
    }
    @PreAuthorize("hasRole('ADMIN')") @PostMapping("/admin/users") Map<String,Object> createUser(@RequestBody Map<String,Object>b,HttpServletRequest r) { role(r,"ADMIN"); String nextRole=roleName(required(b,"role",24)); String pass=password(b);
        String email=required(b,"email",254).toLowerCase(Locale.ROOT),username=Objects.toString(b.get("username"),"").isBlank()?email.substring(0,email.indexOf('@')):b.get("username").toString().trim().toLowerCase(Locale.ROOT),name=required(b,"name",120);
        if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")||!username.matches("[a-z0-9_.-]{3,60}"))throw bad("Enter a valid email and username");
        try{db.update("INSERT INTO app_users(name,username,email,password_hash,role,phone) VALUES(:n,:username,:e,:p,:r,:phone)",new MapSqlParameterSource().addValue("n",name).addValue("username",username).addValue("e",email).addValue("p",passwords.encode(pass)).addValue("r",nextRole).addValue("phone",str(b,"phone","")));}
        catch(org.springframework.dao.DuplicateKeyException e){throw conflict("Email or username is already registered");}
        Map<String,Object> out=one("SELECT id,name,username,email,role,active,phone FROM app_users WHERE username=:username",Map.of("username",username)); if(nextRole.equals("PROVIDER")) db.update("INSERT INTO provider_profiles(user_id,display_name) VALUES(:id,:name)",Map.of("id",out.get("id"),"name",name)); return out; }
    @PreAuthorize("hasRole('ADMIN')") @RequestMapping(path="/admin/users/{id}",method={RequestMethod.PATCH,RequestMethod.PUT}) Map<String,Object> updateUser(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r) { User admin=role(r,"ADMIN"); if(id==admin.id && !bool(b,"active",true)) throw bad("You cannot deactivate your own account");
        if(b.containsKey("role")) {
            String nextRole=roleName(String.valueOf(b.get("role")));
            if(id==admin.id && !nextRole.equals("ADMIN")) throw bad("You cannot change your own admin role");
            db.update("UPDATE app_users SET role=:role WHERE id=:id",Map.of("role",nextRole,"id",id));
            if(nextRole.equals("PROVIDER")) db.update("INSERT INTO provider_profiles(user_id,display_name) VALUES(:id,(SELECT name FROM app_users WHERE id=:id)) ON CONFLICT(user_id) DO NOTHING",Map.of("id",id));
        }
        if(b.containsKey("active")) db.update("UPDATE app_users SET active=:a WHERE id=:id",Map.of("a",bool(b,"active",true),"id",id));
        if(b.containsKey("name")) db.update("UPDATE app_users SET name=:n WHERE id=:id",Map.of("n",required(b,"name",120),"id",id));
        if(b.containsKey("email")) db.update("UPDATE app_users SET email=:e WHERE id=:id",Map.of("e",required(b,"email",254).toLowerCase(Locale.ROOT),"id",id));
        if(b.containsKey("username")) db.update("UPDATE app_users SET username=:username WHERE id=:id",Map.of("username",required(b,"username",60).toLowerCase(Locale.ROOT),"id",id));
        if(b.containsKey("phone")) db.update("UPDATE app_users SET phone=:phone WHERE id=:id",Map.of("phone",str(b,"phone",""),"id",id));
        if(b.containsKey("password")) { String password=password(b); db.update("UPDATE app_users SET password_hash=:p WHERE id=:id",Map.of("p",passwords.encode(password),"id",id)); db.update("DELETE FROM sessions WHERE user_id=:id",Map.of("id",id)); }
        return one("SELECT id,name,username,email,role,active,phone FROM app_users WHERE id=:id",Map.of("id",id)); }
    @PreAuthorize("hasRole('ADMIN')") @PatchMapping("/admin/users/{id}/active") Map<String,Object> updateUserActive(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r){return updateUser(id,Map.of("active",bool(b,"active",true)),r);}
    @PreAuthorize("hasRole('ADMIN')") @PatchMapping("/admin/users/{id}/role") Map<String,Object> updateUserRole(@PathVariable long id,@RequestBody Map<String,Object>b,HttpServletRequest r){return updateUser(id,Map.of("role",required(b,"role",24)),r);}
    @PreAuthorize("hasRole('ADMIN')") @GetMapping("/admin/dashboard") Map<String,Object> dashboard(HttpServletRequest r) { role(r,"ADMIN");
        Object users=scalar("SELECT count(*) FROM app_users WHERE active"),providers=scalar("SELECT count(*) FROM app_users WHERE role='PROVIDER' AND active"),customers=scalar("SELECT count(*) FROM app_users WHERE role='CUSTOMER' AND active"),bookings=scalar("SELECT count(*) FROM bookings");
        List<Map<String,Object>> byCategory=list("SELECT c.id,c.name,count(b.id) bookings FROM categories c LEFT JOIN services s ON s.category_id=c.id LEFT JOIN bookings b ON b.service_id=s.id GROUP BY c.id ORDER BY bookings DESC,c.name",Map.of());
        List<Map<String,Object>> top=list("SELECT u.id,u.name,coalesce(round(avg(r.rating)::numeric,1),0) rating,count(r.id) reviews FROM app_users u LEFT JOIN reviews r ON r.provider_id=u.id WHERE u.role='PROVIDER' AND u.active GROUP BY u.id ORDER BY rating DESC,reviews DESC LIMIT 5",Map.of());
        List<Map<String,Object>> recent=list("SELECT b.id,s.title service,p.name provider,c.name customer,b.scheduled_at,b.status FROM bookings b JOIN services s ON s.id=b.service_id JOIN app_users p ON p.id=s.provider_id JOIN app_users c ON c.id=b.customer_id ORDER BY b.created_at DESC LIMIT 10",Map.of());
        Map<String,Object> result=new LinkedHashMap<>();result.put("users",users);result.put("providers",providers);result.put("customers",customers);result.put("bookings",bookings);result.put("pending",scalar("SELECT count(*) FROM bookings WHERE status='PENDING'"));result.put("byCategory",byCategory);result.put("topProviders",top);
        result.put("totalUsers",users);result.put("totalProviders",providers);result.put("totalCustomers",customers);result.put("totalBookings",bookings);result.put("bookingsPerCategory",byCategory);result.put("topRatedProviders",top);result.put("recentBookings",recent);
        result.put("bookingsByStatus",list("SELECT status,count(*) count FROM bookings GROUP BY status ORDER BY status",Map.of())); return result;
    }
    @GetMapping("/provider/dashboard") Map<String,Object> providerDashboard(HttpServletRequest r){User u=role(r,"PROVIDER");
        Map<String,Object> stats=one("SELECT count(*) FILTER(WHERE status='PENDING') pending,count(*) FILTER(WHERE status='ACCEPTED') accepted,count(*) FILTER(WHERE status='COMPLETED') completed,coalesce(sum(total_price) FILTER(WHERE status='COMPLETED'),0) earnings FROM bookings WHERE provider_profile_id=:id",Map.of("id",u.id));
        stats.put("avgRating",scalar("SELECT coalesce(round(avg(rating)::numeric,1),0) FROM reviews WHERE provider_id=:id",Map.of("id",u.id)));
        stats.put("upcoming",list("SELECT b.id,b.scheduled_at,b.status,b.address,b.total_price,s.title service,c.name customer FROM bookings b JOIN services s ON s.id=b.service_id JOIN app_users c ON c.id=b.customer_id WHERE b.provider_profile_id=:id AND b.scheduled_at>now() AND b.status IN ('PENDING','ACCEPTED') ORDER BY b.scheduled_at LIMIT 10",Map.of("id",u.id)));return stats; }
    @GetMapping("/customer/dashboard") Map<String,Object> customerDashboard(HttpServletRequest r){User u=role(r,"CUSTOMER"); Map<String,Object> result=new LinkedHashMap<>();result.put("upcomingBookings",scalar("SELECT count(*) FROM bookings WHERE customer_id=:id AND scheduled_at>now() AND status IN ('PENDING','ACCEPTED')",Map.of("id",u.id)));result.put("completed",scalar("SELECT count(*) FROM bookings WHERE customer_id=:id AND status='COMPLETED'",Map.of("id",u.id)));result.put("recentActivity",list("SELECT id,status,scheduled_at FROM bookings WHERE customer_id=:id ORDER BY created_at DESC LIMIT 10",Map.of("id",u.id)));return result;}

    private Map<String,Object> booking(long id) { return one("SELECT b.id,b.service_id,s.title service,s.category_id,c.name category,s.provider_id,p.name provider,b.customer_id,cu.name customer,b.scheduled_at,b.address,b.notes,b.status,b.created_at,b.updated_at,b.duration_hours,b.total_price,EXISTS(SELECT 1 FROM reviews rv WHERE rv.booking_id=b.id) reviewed FROM bookings b JOIN services s ON s.id=b.service_id JOIN categories c ON c.id=s.category_id JOIN app_users p ON p.id=s.provider_id JOIN app_users cu ON cu.id=b.customer_id WHERE b.id=:id",Map.of("id",id)); }
    private Map<String,Object> conversationView(long id,long userId) { return one("SELECT c.id,c.booking_id,b.status,s.title service,CASE WHEN b.customer_id=:uid THEN s.provider_id ELSE b.customer_id END other_user_id,CASE WHEN b.customer_id=:uid THEN coalesce(pp.display_name,p.name) ELSE cu.name END other_name,CASE WHEN b.customer_id=:uid THEN pp.photo_url ELSE NULL END other_photo_url,coalesce(last.body,'') last_message,last.created_at last_message_at,(SELECT count(*) FROM messages unread WHERE unread.conversation_id=c.id AND unread.sender_id<>:uid AND unread.read_at IS NULL) unread_count FROM conversations c JOIN bookings b ON b.id=c.booking_id JOIN services s ON s.id=b.service_id JOIN app_users p ON p.id=s.provider_id JOIN app_users cu ON cu.id=b.customer_id LEFT JOIN provider_profiles pp ON pp.user_id=p.id LEFT JOIN LATERAL (SELECT m.body,m.created_at FROM messages m WHERE m.conversation_id=c.id ORDER BY m.created_at DESC,m.id DESC LIMIT 1) last ON true WHERE c.id=:id AND (b.customer_id=:uid OR s.provider_id=:uid)",Map.of("id",id,"uid",userId)); }
    private Map<String,Object> providerProfile(long id) { return one("SELECT u.id,u.name,u.username,u.email,u.phone,p.display_name,p.description,p.hourly_rate,p.availability,p.contact,p.city,p.photo_url,p.availability_status,p.category_id,c.name category FROM app_users u JOIN provider_profiles p ON p.user_id=u.id LEFT JOIN categories c ON c.id=p.category_id WHERE u.id=:id AND u.active=true",Map.of("id",id)); }
    private Map<String,Object> ownedService(long id,long uid) { return one("SELECT * FROM services WHERE id=:id AND provider_id=:p",Map.of("id",id,"p",uid)); }
    private void ensureCategory(long id) { if(!exists("SELECT 1 FROM categories WHERE id=:id AND active",Map.of("id",id))) throw bad("Choose an active category"); }
    private void ensureActiveService(long id) { if(!exists("SELECT 1 FROM services WHERE id=:id AND active",Map.of("id",id))) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service unavailable"); }
    private User auth(HttpServletRequest req) { String t=token(req); long id=jwtTokens.userId(t); List<User> u=db.query("SELECT u.id,u.name,u.email,u.role FROM sessions s JOIN app_users u ON u.id=s.user_id WHERE s.token=:t AND s.user_id=:id AND s.expires_at>now() AND u.active",Map.of("t",t,"id",id),(rs,n)->new User(rs.getLong("id"),rs.getString("name"),rs.getString("email"),rs.getString("role"))); if(u.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required"); return u.get(0); }
    private User role(HttpServletRequest r,String role) { User u=auth(r); if(!u.role.equals(role)) throw forbidden(); return u; }
    private String token(HttpServletRequest r) { String h=r.getHeader("Authorization"); if(h==null||!h.startsWith("Bearer ")) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required"); return h.substring(7); }
    private OffsetDateTime scheduledAt(Map<String,Object>b) {
        try {
            if(b.containsKey("scheduledAt")) return OffsetDateTime.parse(required(b,"scheduledAt",60));
            return LocalDate.parse(required(b,"date",10)).atTime(LocalTime.parse(required(b,"time",8))).atZone(ZoneId.of("Africa/Nairobi")).toOffsetDateTime();
        } catch(Exception e) { if(e instanceof ResponseStatusException rse) throw rse; throw bad("Enter a valid future date and time"); }
    }
    private OffsetDateTime asOffsetDateTime(Object value) {
        if(value instanceof OffsetDateTime dateTime)return dateTime;
        if(value instanceof java.sql.Timestamp timestamp)return timestamp.toInstant().atZone(ZoneId.of("Africa/Nairobi")).toOffsetDateTime();
        if(value instanceof java.time.LocalDateTime dateTime)return dateTime.atZone(ZoneId.of("Africa/Nairobi")).toOffsetDateTime();
        throw new IllegalStateException("Unexpected database date/time value");
    }
    private BigDecimal duration(Map<String,Object>b) {
        try { BigDecimal value=new BigDecimal(Objects.toString(b.getOrDefault("durationHours",1))); if(value.compareTo(BigDecimal.ONE)<0||value.compareTo(BigDecimal.valueOf(8))>0||value.scale()>1)throw new Exception(); return value; }
        catch(Exception e) { throw bad("Duration must be between 1 and 8 hours in half-hour steps"); }
    }
    private String availability(String value) { String v=value.toUpperCase(Locale.ROOT); if(!Set.of("AVAILABLE","BUSY","OFFLINE").contains(v))throw bad("Availability must be AVAILABLE, BUSY, or OFFLINE"); return v; }
    private Map<String,Object> one(String q,Map<String,?> p) { try{return db.queryForMap(q,p);} catch(org.springframework.dao.EmptyResultDataAccessException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found");} }
    private Map<String,Object> one(String q,SqlParameterSource p) { try{return db.queryForMap(q,p);} catch(org.springframework.dao.EmptyResultDataAccessException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found");} }
    private List<Map<String,Object>> list(String q,Map<String,?> p) { return db.query(q,p,(rs,n)->row(rs)); }
    private List<Map<String,Object>> list(String q,SqlParameterSource p) { return db.query(q,p,(rs,n)->row(rs)); }
    private Map<String,Object> row(ResultSet rs) throws SQLException { Map<String,Object> m=new LinkedHashMap<>(); var md=rs.getMetaData(); for(int i=1;i<=md.getColumnCount();i++) m.put(md.getColumnLabel(i),rs.getObject(i)); return m; }
    private Map<String,Object> userRow(ResultSet rs,int n) throws SQLException { Map<String,Object> m=row(rs); m.put("password_hash",rs.getString("password_hash")); return m; }
    private boolean exists(String q,Map<String,?> p) { return !db.query(q,p,(rs,n)->1).isEmpty(); }
    private Object scalar(String q) { return db.getJdbcTemplate().queryForObject(q,Long.class); }
    private Object scalar(String q,Map<String,?> p) { return db.queryForObject(q,p,Long.class); }
    private String required(Map<String,Object>b,String key,int max,Object fallback) { Object value=b.get(key); if(value==null||value.toString().isBlank())value=fallback; String s=Objects.toString(value,"").trim(); if(s.isEmpty()||s.length()>max)throw bad("Enter a valid "+key); return s; }
    private String required(Map<String,Object>b,String key,int max) { String s=Objects.toString(b.get(key),"").trim(); if(s.isEmpty()||s.length()>max) throw bad("Enter a valid "+key); return s; }
    private String password(Map<String,Object>b){String value=required(b,"password",100);if(value.getBytes(StandardCharsets.UTF_8).length>72)throw bad("Password must be 72 UTF-8 bytes or fewer");return value;}
    private String str(Map<String,Object>b,String k,String d) { String s=Objects.toString(b.get(k),d).trim(); if(s.length()>1500) throw bad(k+" is too long"); return s; }
    private long num(Map<String,Object>b,String k) { try{return Long.parseLong(Objects.toString(b.get(k)));}catch(Exception e){throw bad("Enter a valid "+k);} }
    private BigDecimal money(Map<String,Object>b,String k) { try{BigDecimal n=new BigDecimal(Objects.toString(b.get(k))); if(n.signum()<0||n.scale()>2)throw new Exception(); return n;}catch(Exception e){throw bad("Enter a valid non-negative "+k);} }
    private boolean bool(Map<String,Object>b,String k,boolean d) { Object v=b.get(k); return v==null?d:Boolean.parseBoolean(v.toString()); }
    private String roleName(String s) { String r=s.toUpperCase(Locale.ROOT); if(!Set.of("ADMIN","PROVIDER","CUSTOMER").contains(r))throw bad("Role must be ADMIN, PROVIDER, or CUSTOMER"); return r; }
    private ResponseStatusException bad(String s) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,s); }
    private ResponseStatusException conflict(String s) { return new ResponseStatusException(HttpStatus.CONFLICT,s); }
    private ResponseStatusException forbidden() { return new ResponseStatusException(HttpStatus.FORBIDDEN,"You do not have access to this record"); }
    private record User(long id,String name,String email,String role) {}
}
