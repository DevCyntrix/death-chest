package com.github.devcyntrix.deathchest.util.adapter;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import org.bukkit.Keyed;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.io.IOException;

/**
 * Converts a sound to its key. Gson cannot do it because {@link Sound} is an interface instead of an enum since 1.21.3
 */
public class SoundAdapter extends TypeAdapter<Sound> {

    @Override
    public void write(JsonWriter out, Sound value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        // The cast is necessary to support servers where the sound is an enum and servers where it is an interface
        out.value(((Keyed) (Object) value).getKey().toString());
    }

    @Override
    public Sound read(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.STRING) {
            in.skipValue(); // Reports of previous versions contain an object
            return null;
        }
        return Registry.SOUNDS.match(in.nextString());
    }
}
