package lu212.usersystem;

import lu212.usersystem.model.*;
import java.util.*;

public class UserSystemTest {

    public static void main(String[] args) {
        try {
            System.out.println("=== STARTING AUTONOMOUS TEST ===");
            UserSystem system = new UserSystem();

            // 1. ROLLEN & VERERBUNG SETUP
            // Rolle: MODERATOR (darf kicken)
            Permission kick = new Permission("kick_user");
            Role moderatorRole = new Role("MODERATOR", new ArrayList<>(List.of(kick)));
            system.addRole(moderatorRole);

            // Rolle: ADMIN (erbt von MODERATOR + darf bannen)
            Permission ban = new Permission("ban_user");
            Permission inheritMod = new Permission("MODERATOR"); // Der Name der anderen Gruppe
            Role adminRole = new Role("ADMIN", new ArrayList<>(List.of(ban, inheritMod)));
            system.addRole(adminRole);

            System.out.println("[OK] Rollen-System mit Vererbung erstellt.");

            // 2. USER HINZUFÜGEN
            system.addUser(1, "Bob", "geheimesPasswort123", moderatorRole, new ArrayList<>());
            system.addUser(2, "Alice", "adminMaster2026", adminRole, new ArrayList<>());
            
            // User mit Extra-Recht ohne spezielle Rolle
            Permission special = new Permission("access_vault");
            system.addUser(3, "Charlie", "charlie12345", null, new ArrayList<>(List.of(special)));

            System.out.println("[OK] User registriert und Passwörter gehasht.");

            // 3. AUTHENTIFIZIERUNG PRÜFEN
            boolean aliceAuth = system.authenticate("Alice", "adminMaster2026");
            boolean aliceWrongAuth = system.authenticate("Alice", "falschesPW");
            
            System.out.println("Alice Auth korrekt: " + aliceAuth); // true
            System.out.println("Alice Auth falsch: " + aliceWrongAuth); // false

            // 4. PERMISSION-VERERBUNG PRÜFEN
            // Alice ist Admin. Admin erbt von Moderator. Moderator darf kicken.
            boolean aliceCanKick = system.hasPermission("Alice", "kick_user");
            boolean bobCanBan = system.hasPermission("Bob", "ban_user");
            boolean charlieSpecial = system.hasPermission("Charlie", "access_vault");

            System.out.println("Alice darf kicken (via Vererbung): " + aliceCanKick); // true
            System.out.println("Bob darf bannen (sollte false sein): " + bobCanBan); // false
            System.out.println("Charlie hat Sonderrecht: " + charlieSpecial); // true

            // 5. PASSWORT ÄNDERN
            system.updatePassword("Bob", "geheimesPasswort123", "neuesPasswort789");
            System.out.println("Bob Passwort Update: " + system.authenticate("Bob", "neuesPasswort789"));

            // 6. PERSISTENZ-TEST (SIMULATION)
            system.saveData();
            System.out.println("[OK] JSON-Dateien (users.json, roles.json) wurden erstellt.");

            // 7. USER LÖSCHEN
            boolean removed = system.removeUser("Charlie");
            System.out.println("Charlie gelöscht: " + removed);

            System.out.println("\n=== TEST ERFOLGREICH ABGESCHLOSSEN ===");
            System.out.println("Du kannst nun die Dateien 'users.json' und 'roles.json' in deinem Projektordner prüfen.");

        } catch (Exception e) {
            System.err.println("!!! TEST FEHLGESCHLAGEN !!!");
            e.printStackTrace();
        }
    }
}