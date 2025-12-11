package com.swiftaid.contact;

import com.swiftaid.contact.dto.ContactResponse;
import com.swiftaid.contact.dto.CreateContactRequest;
import com.swiftaid.contact.dto.UpdateContactRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contacts")
@CrossOrigin(origins = "*")
public class EmergencyContactController {
    private final EmergencyContactService contactService;

    public EmergencyContactController(EmergencyContactService contactService) {
        this.contactService = contactService;
    }

    @PostMapping
    public ResponseEntity<?> createContact(@Valid @RequestBody CreateContactRequest request, Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            String role = getRole(authentication);
            
            // Admin cannot create contacts
            if ("ADMIN".equals(role)) {
                throw new AccessDeniedException("Admin users cannot create emergency contacts");
            }

            ContactResponse response = contactService.createContact(userId, request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to create contact: " + e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<?> getAllContacts(Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            String role = getRole(authentication);
            
            // Admin cannot access contacts
            if ("ADMIN".equals(role)) {
                throw new AccessDeniedException("Admin users cannot access emergency contacts");
            }

            List<ContactResponse> contacts = contactService.getAllContacts(userId);
            return ResponseEntity.ok(contacts);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve contacts: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateContact(@PathVariable Long id, 
                                           @Valid @RequestBody UpdateContactRequest request,
                                           Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            String role = getRole(authentication);
            
            // Admin cannot update contacts
            if ("ADMIN".equals(role)) {
                throw new AccessDeniedException("Admin users cannot update emergency contacts");
            }

            ContactResponse response = contactService.updateContact(userId, id, request);
            return ResponseEntity.ok(response);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to update contact: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteContact(@PathVariable Long id, Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            String role = getRole(authentication);
            
            // Admin cannot delete contacts
            if ("ADMIN".equals(role)) {
                throw new AccessDeniedException("Admin users cannot delete emergency contacts");
            }

            contactService.deleteContact(userId, id);
            return ResponseEntity.ok(Map.of("message", "Contact deleted successfully"));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete contact: " + e.getMessage()));
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return ResponseEntity.badRequest().body(errors);
    }

    private Long getUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Long) {
            return (Long) authentication.getPrincipal();
        }
        throw new IllegalStateException("User not authenticated");
    }

    private String getRole(Authentication authentication) {
        if (authentication != null && authentication.getAuthorities() != null && !authentication.getAuthorities().isEmpty()) {
            String authority = authentication.getAuthorities().iterator().next().getAuthority();
            return authority.replace("ROLE_", "");
        }
        throw new IllegalStateException("User role not found");
    }
}


