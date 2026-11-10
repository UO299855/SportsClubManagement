package ips.clubmanagement.ui.contract;

import javax.swing.*;
import java.util.function.Consumer;

/**
 * A host panel houses specific screens
 * @param <T> The type of relevant information: Employee, Member...
 */
public interface HostPanel<T> {
    JFrame getParentWindow();
    void requestShow(TerminalScreen<T> screen, NavMenuElement<T> menuElement);
    void backToParent();

    <S extends TerminalScreen<T>> void navigateTo(S targetScreen, Consumer<S> preparer);

    /**
     * Navega a la pantalla cuyo título coincida con el nombre indicado.
     *
     * @param screenTitle Título exacto de la pantalla destino (ej. "Gestión de bonos")
     */
    void show(String screenTitle);

    /**
     * Navega a la pantalla cuyo título coincida con el nombre indicado,
     * permitiendo preparar/configurar su vista antes de mostrarla.
     *
     * @param screenTitle Título exacto de la pantalla destino
     * @param preparer     Consumer/Callback con safe downcast a TerminalScreen<T>
     */
    void show(String screenTitle, Consumer<TerminalScreen<T>> preparer);
}
