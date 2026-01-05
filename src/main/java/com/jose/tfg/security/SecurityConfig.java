package com.jose.tfg.security;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.vaadin.flow.spring.security.VaadinWebSecurity;
import com.jose.tfg.view.LoginView;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;



@Configuration
@EnableWebSecurity
public class SecurityConfig extends VaadinWebSecurity {


    private UserDetailsServiceImpl uds;



    public SecurityConfig(UserDetailsServiceImpl uds) {
        this.uds =uds;
    }







    @Override
    protected void configure(HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.GET,"/files/preview/**", "/files/modelo/**").permitAll());


        super.configure(http);



        setLoginView(http, LoginView.class);

        http.formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/inicio",true));

        http.logout(logout -> logout.logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout").permitAll());

        http.csrf(csrf -> csrf.ignoringRequestMatchers("/logout"));
    }





    @Bean
    public PasswordEncoder codificadorDePassword() {
        return new BCryptPasswordEncoder();
    }


    @Bean
    public DaoAuthenticationProvider autenticador() {
        DaoAuthenticationProvider proveedor=new DaoAuthenticationProvider();
        proveedor.setUserDetailsService(uds);
        proveedor.setPasswordEncoder(codificadorDePassword());
        System.out.println("Autenticador de login listo");
        return proveedor;
    }
}
