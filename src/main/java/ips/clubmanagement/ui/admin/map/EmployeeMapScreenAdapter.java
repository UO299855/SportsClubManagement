package ips.clubmanagement.ui.admin.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.member.map.MapScreen;

import javax.swing.*;
import java.awt.*;

public class EmployeeMapScreenAdapter extends AbstractTerminalScreen<Employee> {

    private final MapScreen mapScreen;

    public EmployeeMapScreenAdapter(HostPanel<Employee> parent) {
        super(parent);
        // Instanciamos el MapScreen original. 
        // Pasamos null como HostPanel ya que el padre real lo gestiona este Adapter.
        this.mapScreen = new MapScreen(null);
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel centerPanel = mapScreen.getCenterPanel();
        
        // Obtenemos el panel norte del BorderLayout para quitar el checkbox
        BorderLayout layout = (BorderLayout) centerPanel.getLayout();
        Component northComponent = layout.getLayoutComponent(BorderLayout.NORTH);
        
        if (northComponent instanceof JPanel northPanel) {
            // El Panel Norte añade: 0 = JButton, 1 = SearchableCombo, 2 = JCheckBox
            if (northPanel.getComponentCount() > 2) {
                northPanel.remove(2); // Eliminamos el checkbox que depende de Member
            }
        }
        
        return centerPanel;
    }

    @Override
    public String getScreenTitle() {
        return mapScreen.getScreenTitle();
    }

    @Override
    public void onShow(Employee employee) {
        // MapScreen.onShow(Member) llama a setReservedForToday(m), el cual requiere m.getId().
        // Creamos un Member ficticio con un ID inexistente para que la lista de reservas devuelva vacío,
        // garantizando que el mapa cargue correctamente todas las instalaciones.
        Member dummyMember = new Member();
        dummyMember.setId(-1); 
        
        mapScreen.onShow(dummyMember);
    }
}