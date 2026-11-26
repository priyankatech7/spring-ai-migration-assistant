# Spring Security 5 to 6 migration guide

## WebSecurityConfigurerAdapter is gone
Before (Spring Security 5):

```java
@Configuration
public class SecurityConfig extends WebSecurityConfigurerAdapter {
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable()
            .authorizeRequests()
                .antMatchers("/public/**").permitAll()
                .anyRequest().authenticated()
            .and().httpBasic();
    }
}
```

After (Spring Security 6):

```java
@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/public/**").permitAll()
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
```

## Key changes
- Extend nothing; expose a `SecurityFilterChain` bean.
- `authorizeRequests()` -> `authorizeHttpRequests()`.
- `antMatchers()`, `mvcMatchers()`, `regexMatchers()` -> `requestMatchers()`.
- `.and()` chaining is deprecated; use the lambda DSL for every section.
- `AuthenticationManager` is no longer exposed by overriding a method. Get it from `AuthenticationConfiguration` or build it explicitly.
- In-memory or JDBC users: declare a `UserDetailsService` bean instead of overriding `configure(AuthenticationManagerBuilder)`.
- `@EnableGlobalMethodSecurity` -> `@EnableMethodSecurity` (prePostEnabled is on by default).
- Only disable CSRF for stateless APIs that use tokens, never for browser sessions.

## OAuth 2.0 resource servers
```java
http.oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
```
Configure `spring.security.oauth2.resourceserver.jwt.issuer-uri`. Scopes become authorities with the `SCOPE_` prefix, for example `hasAuthority("SCOPE_payments:write")`.
