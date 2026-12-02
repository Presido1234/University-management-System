/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package uni;

/**
 *
 * @author dell
 */
public class Uni {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        DbSetup.ensureSchema();
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new loginpage().setVisible(true);
            }
        });
    }
    
}
