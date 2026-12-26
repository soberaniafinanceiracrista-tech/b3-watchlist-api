package flavio.API.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/memoria").setViewName("forward:/memoria/index.html");
        registry.addViewController("/memoria/").setViewName("forward:/memoria/index.html");
    }
}
