package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.Input;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ImpactInputTest {
    private final Set<Integer> keys=new HashSet<>(),buttons=new HashSet<>();
    private final Input input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class<?>[]{Input.class},
        (proxy,method,args)->switch(method.getName()) {
            case "isKeyJustPressed","isKeyPressed"->keys.contains((Integer)args[0]);
            case "isButtonJustPressed","isButtonPressed"->buttons.contains((Integer)args[0]);
            default->method.getReturnType()==boolean.class?false:method.getReturnType()==int.class?0:null;
        });
    private final GameControls controls=new GameControls(new ControlSettingsService(ControlSettingsStore.memory()),()->input);

    @Test void shortClickAndDashSurviveReleaseDuringAStopAndAreConsumedOnce() {
        buttons.add(Input.Buttons.LEFT);keys.add(Input.Keys.SHIFT_LEFT);controls.bufferCombatPresses();
        buttons.clear();keys.clear();controls.bufferCombatPresses();
        assertTrue(controls.pressedOrBuffered(ControlAction.ATTACK));
        assertTrue(controls.justPressedOrBuffered(ControlAction.DASH));
        assertFalse(controls.pressedOrBuffered(ControlAction.ATTACK));
        assertFalse(controls.justPressedOrBuffered(ControlAction.DASH));
    }
    @Test void focusAndMenuGuardsCancelPendingCombatButDoNotBufferMenuActions() {
        buttons.add(Input.Buttons.LEFT);keys.add(Input.Keys.SHIFT_LEFT);keys.add(Input.Keys.TAB);
        controls.bufferCombatPresses();controls.blockUntilReleased();
        buttons.clear();keys.clear();
        assertFalse(controls.pressedOrBuffered(ControlAction.ATTACK));assertFalse(controls.justPressedOrBuffered(ControlAction.DASH));
        assertFalse(controls.justPressedOrBuffered(ControlAction.BOONS));
        buttons.add(Input.Buttons.LEFT);controls.bufferCombatPresses();buttons.clear();controls.discardBufferedCombatPresses();
        assertFalse(controls.pressedOrBuffered(ControlAction.ATTACK));
    }
}
