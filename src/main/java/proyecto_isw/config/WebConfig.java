package proyecto_isw.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Configura rutas para servir archivos estáticos almacenados fuera del classpath
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // Obtiene y normaliza la ruta absoluta de la carpeta "uploads" en el directorio de trabajo
        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();

        // Convierte la ruta a formato URI 
        String location = uploadDir.toUri().toString();

        // Asegura que la URI termine con "/" para evitar problemas al resolver subcarpetas y archivos
        if (!location.endsWith("/")) {
            location += "/";
        }

        // Mapea las peticiones HTTP "/uploads/**" hacia la carpeta física resuelta
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
