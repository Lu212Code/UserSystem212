package lu212.usersystem;

import lu212.usersystem.model.*;
import org.mindrot.jbcrypt.BCrypt; // Standard Library für Password Hashing

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.*;

public class UserSystem {

    // Schneller Zugriff über den Namen
    private final Map<String, User> userDatabase = new HashMap<>();
    private final Set<Long> occupiedIds = new HashSet<>(); // Für schnelle ID-Prüfung
    private final Map<String, Role> roleDatabase = new HashMap<>(); // Wichtig für die Vererbung
    
    private final ObjectMapper mapper = new ObjectMapper();
    private final String USER_FILE = "users.json";
    private final String ROLE_FILE = "roles.json";

    // KONSTRUKTOR
    public UserSystem() {
        try {
            loadData();
        } catch (Exception e) {
            System.err.println("Fehler beim Laden der Daten: " + e.getMessage());
            // Falls die Dateien noch nicht existieren, ist das beim ersten Start normal.
        }
    }
    
    /**
     * Registriert einen neuen User und verschlüsselt das Passwort sofort.
     */
    public void addUser(long id, String name, String rawPassword, Role role, List<Permission> extra) throws Exception {
        // Validierung
        if (userDatabase.containsKey(name)) throw new Exception("Name bereits vergeben!");
        if (occupiedIds.contains(id)) throw new Exception("ID bereits vergeben!");
        if (rawPassword.length() < 8) throw new Exception("Passwort zu kurz!");

        String hashed = BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
        User newUser = new User(id, name, role, extra);
        newUser.setPasswordHash(hashed);
        
        userDatabase.put(name, newUser);
        occupiedIds.add(id);
        saveData();
    }
    
    public void updatePassword(String name, String oldPassword, String newPassword) throws Exception {
        if (authenticate(name, oldPassword)) {
            User user = userDatabase.get(name);
            user.setPasswordHash(BCrypt.hashpw(newPassword, BCrypt.gensalt(12)));
        } else {
            throw new Exception("Altes Passwort falsch!");
        }
        saveData();
    }

    /**
     * Prüft, ob das eingegebene Passwort zum gespeicherten Hash passt.
     */
    public boolean authenticate(String name, String rawPassword) {
        User user = userDatabase.get(name);
        if (user == null) return false;
        
        return BCrypt.checkpw(rawPassword, user.getPasswordHash());
    }

    /**
     * Prüft Berechtigungen: Schaut in der Rolle UND in den User-Permissions nach.
     */
    public boolean hasPermission(String userName, String permissionValue) {
        User user = userDatabase.get(userName);
        if (user == null) return false;

        // 1. Direkte User-Permissions prüfen
        if (checkList(user.getPermissions(), permissionValue, new HashSet<>())) return true;

        // 2. Rollen-Permissions (inkl. Vererbung) prüfen
        if (user.getRole() != null) {
            return checkRoleRecursive(user.getRole(), permissionValue, new HashSet<>());
        }

        return false;
    }
    
    /**
     * Entfernt einen User anhand seines Namens aus dem System.
     * @param name Der Name des zu löschenden Users.
     * @return true, wenn der User existierte und entfernt wurde, sonst false.
     */
    public boolean removeUser(String name) {
        User user = userDatabase.remove(name);
        if (user != null) {
            occupiedIds.remove(user.getId()); // ID wieder freigeben
            try {
				saveData();
			} catch (Exception e) {
				e.printStackTrace();
			}
            return true;
        }
        return false;
    }
    
    public Collection<User> getAllUsers() {
        return Collections.unmodifiableCollection(userDatabase.values());
    }
    
    /**
     * Prüft rekursiv, ob eine Rolle oder deren "geerbte" Rollen die Permission besitzen.
     * Der 'visited' Set verhindert Endlosschleifen (falls Rolle A Rolle B erbt und umgekehrt).
     */
    private boolean checkRoleRecursive(Role role, String targetPermission, Set<String> visited) {
        if (role == null || visited.contains(role.getName())) return false;
        visited.add(role.getName());

        for (Permission p : role.getPermissions()) {
            // Ist es die gesuchte Permission?
            if (p.getValue().equals(targetPermission)) return true;

            // Ist die Permission ein Verweis auf eine andere Gruppe/Rolle?
            Role inheritedRole = roleDatabase.get(p.getValue());
            if (inheritedRole != null) {
                if (checkRoleRecursive(inheritedRole, targetPermission, visited)) return true;
            }
        }
        return false;
    }

    // Hilfsmethode für die Liste
    private boolean checkList(List<Permission> permissions, String target, Set<String> visited) {
        for (Permission p : permissions) {
            if (p.getValue().equals(target)) return true;
            Role inherited = roleDatabase.get(p.getValue());
            if (inherited != null && checkRoleRecursive(inherited, target, visited)) return true;
        }
        return false;
    }
    
    public void addRole(Role role) {
        roleDatabase.put(role.getName(), role);
        try {
			saveData();
		} catch (Exception e) {
			e.printStackTrace();
		}
    }
    
    /**
     * Entfernt eine Rolle aus dem System.
     * Wichtig: Alle User, die diese Rolle hatten, werden auf 'null' gesetzt.
     */
    public boolean removeRole(String roleName) {
        if (!roleDatabase.containsKey(roleName)) return false;

        // 1. Rolle aus der Datenbank entfernen
        roleDatabase.remove(roleName);

        // 2. Referenzen bei den Usern bereinigen (Wichtig für die Konsistenz!)
        for (User user : userDatabase.values()) {
            if (user.getRole() != null && user.getRole().getName().equals(roleName)) {
                user.setRole(null);
            }
        }

        // 3. Änderungen speichern
        try {
            saveData();
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return true;
    }
    
    public void saveData() throws Exception {
        // Wir speichern die Values der Maps
        mapper.writeValue(new File(USER_FILE), userDatabase.values());
        mapper.writeValue(new File(ROLE_FILE), roleDatabase.values());
        System.out.println("Daten erfolgreich gesichert!");
    }

    /**
     * Lädt alle Daten aus den JSON-Dateien.
     */
    public void loadData() throws Exception {
        File uFile = new File(USER_FILE);
        File rFile = new File(ROLE_FILE);

        if (rFile.exists()) {
            List<Role> roles = mapper.readValue(rFile, new TypeReference<List<Role>>(){});
            for (Role r : roles) addRole(r);
        }

        if (uFile.exists()) {
            List<User> users = mapper.readValue(uFile, new TypeReference<List<User>>(){});
            for (User u : users) {
                userDatabase.put(u.getName(), u);
                occupiedIds.add(u.getId());
            }
        }
        System.out.println("Daten erfolgreich geladen!");
    }
}