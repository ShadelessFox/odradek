package sh.adelessfox.odradek.settings.gson;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.Comparator;
import java.util.ServiceLoader;

public interface GsonAdapterProvider {
    static Gson createGson() {
        var builder = new GsonBuilder()
            .setPrettyPrinting()
            .serializeNulls();
        ServiceLoader.load(GsonAdapterProvider.class).stream()
            .map(ServiceLoader.Provider::get)
            .sorted(Comparator.comparingInt(GsonAdapterProvider::order))
            .forEach(provider -> provider.configure(builder));
        return builder.create();
    }

    void configure(GsonBuilder builder);

    int order();
}
