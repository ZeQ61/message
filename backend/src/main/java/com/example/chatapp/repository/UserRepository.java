package com.example.chatapp.repository;

import com.example.chatapp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Modifying
    @Query("""
            update User u set u.profileImageUrl = :replacement
            where u.profileImageUrl is null or u.profileImageUrl = ''
               or u.profileImageUrl like '%google.com%' or u.profileImageUrl like '%vecteezy.com%'
            """)
    int repairProfileImages(String replacement);

    // Kullanıcı adından kullanıcı bulmak için method
    Optional<User> findByUsername(String username);

    // Email adresinden kullanıcı bulmak için method
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByUsername(String email);
    
    // Kullanıcı adına göre arama (case-insensitive)
    List<User> findByUsernameContainingIgnoreCase(String username);
    
    // Kullanıcı adına göre arama (case-insensitive) - belirli bir ID'yi hariç tut
    List<User> findByUsernameContainingIgnoreCaseAndIdNot(String username, Long userId);
    
    // Kullanıcı arama (kullanıcı adı, e-posta, isim veya soyad ile)
    List<User> findByUsernameContainingOrEmailContainingOrIsimContainingOrSoyadContaining(
            String username, String email, String isim, String soyad);

}
