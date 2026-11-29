package proyecto_isw.model.enums;

public enum CategoriaReporte {
    INFRAESTRUCTURA("Infraestructura"),
    MOBILIARIO_Y_EQUIPAMIENTO("Mobiliario y Equipamiento"),
    SERVICIOS_BASICOS("Servicios Básicos"),
    LIMPIEZA_Y_AREAS_COMUNES("Limpieza y Áreas Comunes"),
    TECNOLOGIA_E_INTERNET("Tecnología e Internet"),
    SEGURIDAD_Y_PREVENCION("Seguridad y Prevención"),
    SERVICIOS_ESCOLARES("Servicios Escolares"),
    SERVICIOS_ACADEMICOS("Servicios Académicos"),
    SERVICIOS_ADMINISTRATIVOS("Servicios Administrativos");

    private final String etiqueta;

    CategoriaReporte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
