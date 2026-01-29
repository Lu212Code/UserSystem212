package lu212.usersystem.model;

import java.util.List;

public class User {

	private long id;
	private String name;
	private Role role;
	private List<Permission> permissions;
	private String passwordHash;
	
	public User() {}
	public User(long id, String name, Role role, List<Permission> permissions) {
		this.id = id;
		this.name = name;
		this.role = role;
		this.permissions = permissions;
	}

	public long getId() {return id;}
	public void setId(long id) {this.id = id;}
	public String getName() {return name;}
	public void setName(String name) {this.name = name;}
	public Role getRole() {return role;}
	public void setRole(Role role) {this.role = role;}
	public List<Permission> getPermissions() {return permissions;}
	public void setPermissions(List<Permission> permissions) {this.permissions = permissions;}
	public String getPasswordHash() { return passwordHash; }
	public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
