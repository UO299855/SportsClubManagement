package ips.clubmanagement.ui.component;

import java.awt.Component;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class DataTermsDialog {

    public static void show(Component parent) {
        JTextArea terms = new JTextArea("""
                Términos de uso de los datos personales

                El club utiliza los datos de sus socios para gestionar su pertenencia,
                las reservas, inscripciones, bonos y pagos relacionados con sus servicios.

                Los datos serán consultados por el personal autorizado cuando sean
                necesarios para realizar sus funciones y se conservarán durante el tiempo
                necesario para la gestión del club y las obligaciones aplicables.

                El socio puede consultar sus datos y solicitar su rectificación al
                responsable de datos. También puede solicitar el acceso, la eliminación
                o la oposición al tratamiento de sus datos a través del club.

                Al aceptar estos términos, el socio declara haber recibido esta
                información sobre el uso de sus datos personales.
                """, 14, 55);
        terms.setEditable(false);
        terms.setLineWrap(true);
        terms.setWrapStyleWord(true);
        terms.setCaretPosition(0);
        JOptionPane.showMessageDialog(parent, new JScrollPane(terms),
                "Términos de uso de los datos", JOptionPane.INFORMATION_MESSAGE);
    }
}
