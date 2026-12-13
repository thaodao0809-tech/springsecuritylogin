package vn.edu.hcmute.uteshop;

public record AccountView(Long id, String username, String email, String fullName, String images,
                          String roleName, boolean enabled) {}
