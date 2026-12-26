package app.orchestra.client;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** A single configurable client module with its own metadata and state binding. */
public final class Module {
    private final String name;
    private final String description;
    private final String category;
    private final Supplier<Boolean> stateReader;
    private final Consumer<Boolean> stateWriter;

    public Module(String name,String description,String category,Supplier<Boolean> stateReader,Consumer<Boolean> stateWriter) {
        this.name=name;
        this.description=description;
        this.category=category;
        this.stateReader=stateReader;
        this.stateWriter=stateWriter;
    }

    public String name(){return name;}
    public String description(){return description;}
    public String category(){return category;}
    public boolean enabled(){return stateReader.get();}
    public void toggle(){stateWriter.accept(!enabled());}
}
