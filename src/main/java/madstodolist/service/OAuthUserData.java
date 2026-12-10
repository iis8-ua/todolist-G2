package madstodolist.service;

public class OAuthUserData {
    private final String provider;
    private final String providerUserId;
    private final String email;
    private final String nombre;
    private final String imagenUrl;

    public OAuthUserData(String provider, String providerUserId, String email, String nombre, String imagenUrl) {
        this.provider = provider;
        this.providerUserId = providerUserId;
        this.email = email;
        this.nombre = nombre;
        this.imagenUrl = imagenUrl;
    }

    public String getProvider() { return provider; }
    public String getProviderUserId() { return providerUserId; }
    public String getEmail() { return email; }
    public String getNombre() { return nombre; }
    public String getImagenUrl() { return imagenUrl; }
}
