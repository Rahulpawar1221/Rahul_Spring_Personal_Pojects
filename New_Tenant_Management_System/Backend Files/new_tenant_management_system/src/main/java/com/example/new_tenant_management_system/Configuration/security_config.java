package com.example.new_tenant_management_system.Configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.util.List;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
@Configuration
@EnableWebSecurity
//@Order(1)
public class security_config {

    @Autowired
    private jwt_authentication_filter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            //.anonymous(anonymous -> {})
            .authorizeHttpRequests(auth -> auth
            		
            		.requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()

            		.requestMatchers(
            		        "/api/user/login",
            		        "/api/user/send-otp",
            		        "/api/user/verify-otp",
            		        "/api/user/complete-registration",
            		        "/api/user/forgot-password",
            		        "/api/user/verify-forgot-password-otp",
            		        "/api/user/reset-password",
            		        "/api/user/forgot-username",
            		        "/api/landlord/send-otp",
            		        "/api/landlord/verify-otp",
            		        "/api/landlord/complete-registration",
            		        "/api/landlord/submit-details",
            		        "/api/landlord/resend-otp",
            		        "/api/landlord/track-application",
            		        "/api/landlord/re-apply",
            		        "/api/landlord/get-tc",
            		        "/api/landlord/submit-tc",
            		        "/api/landlord/withdraw-application",
            		        "/api/landlord/escalate-to-super-admin"
            		    ).permitAll()
            		
                //========================Authenticated End Points ========================
                .requestMatchers("/api/super-admin/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/landlord/**").hasRole("LANDLORD")
                .requestMatchers("/api/tenant/**").hasRole("TENANT")
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:4200"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        // ✅ Preflight response cached for 1 hour — avoids repeated OPTIONS calls
        configuration.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
