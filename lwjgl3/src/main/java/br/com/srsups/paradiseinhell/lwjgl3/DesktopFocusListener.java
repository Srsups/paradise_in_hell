package br.com.srsups.paradiseinhell.lwjgl3;

import br.com.srsups.paradiseinhell.Main;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import java.util.Objects;
import org.lwjgl.glfw.GLFW;

/** Publish event values: LWJGL's cached focus/iconified fields are updated after these callbacks. */
public final class DesktopFocusListener extends Lwjgl3WindowAdapter {
    private final Main game;
    private boolean focused=true,minimized;

    public DesktopFocusListener(Main game){this.game=Objects.requireNonNull(game);}
    @Override public void created(Lwjgl3Window window) {
        // The backend invokes created while the GLFW window is still hidden. Sample after setVisible.
        window.postRunnable(()->{
            if(window.getWindowHandle()==0)return;
            focused=GLFW.glfwGetWindowAttrib(window.getWindowHandle(),GLFW.GLFW_FOCUSED)==GLFW.GLFW_TRUE;
            minimized=GLFW.glfwGetWindowAttrib(window.getWindowHandle(),GLFW.GLFW_ICONIFIED)==GLFW.GLFW_TRUE;
            publish();
        });
    }
    @Override public void focusLost(){focused=false;publish();}
    @Override public void focusGained(){focused=true;publish();}
    @Override public void iconified(boolean value){minimized=value;publish();}
    private void publish(){game.windowPresenceChanged(focused,minimized);}
}
