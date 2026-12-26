package app.orchestra.client;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
/** Typed setting descriptor used by modules and rendered generically by ClickGUI. */
public final class ModuleSetting {
    public enum Type {
    TOGGLE,SLIDER,MODE,COLOR
    }
    private final String name;
    private final Type type;
    private final Supplier<Object> getter;
    private final Consumer<Object> setter;
    private final double min,max;
    private final List<String> modes;
    private ModuleSetting(String n,Type t,Supplier<Object> g,Consumer<Object> s,double min,double max,List<String> modes) {
        name=n;
        type=t;
        getter=g;
        setter=s;
        this.min=min;
        this.max=max;
        this.modes=modes;
    }
    public static ModuleSetting toggle(String n,Supplier<Boolean> g,Consumer<Boolean> s) {
        return new ModuleSetting(n,Type.TOGGLE,()->g.get(),v->s.accept((Boolean)v),0,1,List.of());
    }
    public static ModuleSetting slider(String n,double min,double max,Supplier<Float> g,Consumer<Float> s) {
        return new ModuleSetting(n,Type.SLIDER,()->g.get(),v->s.accept(((Number)v).floatValue()),min,max,List.of());
    }
    public static ModuleSetting mode(String n,List<String> modes,Supplier<String> g,Consumer<String> s) {
        return new ModuleSetting(n,Type.MODE,()->g.get(),v->s.accept((String)v),0,0,List.copyOf(modes));
    }
    public static ModuleSetting color(String n,Supplier<Integer> g,Consumer<Integer> s) {
        return new ModuleSetting(n,Type.COLOR,()->g.get(),v->s.accept(((Number)v).intValue()),0,0,List.of());
    }
    public String name() {
        return name;
    }
    public Type type() {
        return type;
    }
    public Object value() {
        return getter.get();
    }
    public void set(Object v) {
        setter.accept(v);
    }
    public double min() {
        return min;
    }
    public double max() {
        return max;
    }
    public List<String> modes() {
        return modes;
    }
}
