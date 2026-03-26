package org.vinni;

import org.vinni.balanceador.gui.PrincipalLb;

/**
 * Hello world!
 *
 */
public class App 
{
    public static void main( String[] args )
    {
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new PrincipalLb().setVisible(true);
            }
        });
    }
}
