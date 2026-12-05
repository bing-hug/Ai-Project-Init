package com.annualmeeting.service.config;

import com.annualmeeting.service.auth.AuthInterceptor;
import com.annualmeeting.service.file.FileStore;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 拦截器与静态资源：所有业务请求都从 /annual-meetings 进来。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AppProps props;

    public WebConfig(AuthInterceptor authInterceptor, AppProps props) {
        this.authInterceptor = authInterceptor;
        this.props = props;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/annual-meetings");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = FileStore.resolveRoot(props.storageRoot());
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(root.toUri().toString());
    }
}
