package net.nixoria.items;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Objects;

/** Persist the server's runtime switch. Models and saved item IDs are never unregistered. */
public final class NixoriaConfig {
    private static volatile boolean enabled=true;
    private static Path file;
    private NixoriaConfig(){}
    public static boolean isEnabled(){return enabled;}
    public static synchronized void initialize(Path path) throws IOException {
        file=Objects.requireNonNull(path);
        reload();
    }
    public static synchronized void reload() throws IOException {
        if(file==null)throw new IOException("Die Konfiguration wurde noch nicht initialisiert.");
        if(!Files.exists(file)){write(enabled);return;}
        try {
            var json=JsonParser.parseString(Files.readString(file,StandardCharsets.UTF_8)).getAsJsonObject();
            var value=json.get("enabled");
            if(value==null||!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isBoolean())
                throw new IOException("enabled muss true oder false sein.");
            enabled=value.getAsBoolean();
        } catch(RuntimeException e) {throw new IOException("Ungültige JSON-Konfiguration: "+e.getMessage(),e);}
    }
    public static synchronized void setEnabled(boolean value) throws IOException {
        if(file==null)throw new IOException("Die Konfiguration wurde noch nicht initialisiert.");
        write(value);enabled=value;
    }
    private static void write(boolean value) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp=Files.createTempFile(file.toAbsolutePath().getParent(),"nixoria-utils-",".tmp");
        try {
            Files.writeString(temp,"{\n  \"enabled\": "+value+"\n}\n",StandardCharsets.UTF_8);
            try {Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
    }
}
