package io.github.progoza.helper;

import java.util.List;
import io.github.progoza.helper.model.Settings;


public class App {

    public static void main( String[] args )
    {
        System.out.println( "HelperApp v1.1" );
        boolean silentDefaults = List.of(args).stream().filter(x -> x.equals("-silent") || x.equals("-S")).findFirst().isPresent();
        if (silentDefaults) {
            System.out.println("Uzywam trybu silent - będę pobierał tylko konieczne dane - pozostałe pozostaną domyślne.");
        }
        Settings settings = new Settings();

        if (args.length > 0) {
            switch (args[0]) {
                case "rentcalc":
                    new RentcalcApp(silentDefaults, settings).run();
                    break;
                default:
                    System.out.println( "Wybierz aplikację do uruchomienia jako pierwszy argument: rentcalc");
                    System.exit(1);
                    break;
            }
        }
    }
}
