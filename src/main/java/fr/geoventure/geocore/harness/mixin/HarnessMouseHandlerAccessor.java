package fr.geoventure.geocore.harness.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Harness: synthetic mouse events through the vanilla handler. */
@Mixin(MouseHandler.class)
public interface HarnessMouseHandlerAccessor {

    //? if >=1.21.11 {
    /*@Invoker("onButton")
    void geocore$onButton(long window, net.minecraft.client.input.MouseButtonInfo button, int action);
    *///?} else {
    @Invoker("onPress")
    void geocore$onPress(long window, int button, int action, int modifiers);
    //?}

    //? if >=26.3 {
    /*@Invoker("onMove")
    void geocore$onMove(long window, double x, double y, double dx, double dy);
    *///?} else {
    @Invoker("onMove")
    void geocore$onMove(long window, double x, double y);
    //?}

    @Invoker("onScroll")
    void geocore$onScroll(long window, double xOffset, double yOffset);

    //? if >=26.4 {
    /*@org.spongepowered.asm.mixin.gen.Accessor("xpos")
    double geocore$xpos();

    @org.spongepowered.asm.mixin.gen.Accessor("ypos")
    double geocore$ypos();
    *///?}
}
