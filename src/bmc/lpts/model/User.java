package bmc.lpts.model;

public class User {
    private int userId;
    private String username, password, fullName, role, phone, email, bankAccount;

    public User() {}
    public User(int userId, String username, String fullName, String role) {
        this.userId = userId; this.username = username; this.fullName = fullName; this.role = role;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String u) { this.username = u; }
    public String getPassword() { return password; }
    public void setPassword(String p) { this.password = p; }
    public String getFullName() { return fullName; }
    public void setFullName(String f) { this.fullName = f; }
    public String getRole() { return role; }
    public void setRole(String r) { this.role = r; }
    public String getPhone() { return phone; }
    public void setPhone(String p) { this.phone = p; }
    public String getEmail() { return email; }
    public void setEmail(String e) { this.email = e; }
    public String getBankAccount() { return bankAccount; }
    public void setBankAccount(String b) { this.bankAccount = b; }
}
