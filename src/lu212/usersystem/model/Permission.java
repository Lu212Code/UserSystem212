package lu212.usersystem.model;

public class Permission {

	private String value;
	
	public Permission() {}
	public Permission(String value) {
		this.value = value;
	}
	
	public String getValue() {return value;}
	public void setValue(String value) {this.value = value;}
}
