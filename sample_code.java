public class UserService {
    private Map<Long, User> users = new HashMap<>();
    
    public User getUser(Long id) {
        return users.get(id);
    }
    
    public void saveUser(User user) {
        users.put(user.getId(), user);
    }
    
    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    public void deleteUser(Long id) {
        users.remove(id);
    }
}