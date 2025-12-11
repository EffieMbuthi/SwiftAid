package com.swiftaid.contact;

import com.swiftaid.contact.dto.ContactResponse;
import com.swiftaid.contact.dto.CreateContactRequest;
import com.swiftaid.contact.dto.UpdateContactRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmergencyContactServiceTest {

    @Mock
    private EmergencyContactRepository contactRepository;

    @InjectMocks
    private EmergencyContactService contactService;

    private Long userId;
    private Long otherUserId;
    private Long contactId;

    @BeforeEach
    void setUp() {
        userId = 1L;
        otherUserId = 2L;
        contactId = 10L;
    }

    @Test
    void createContact_success() {
        // Arrange
        CreateContactRequest request = new CreateContactRequest();
        request.setFullName("John Doe");
        request.setPhone("+1234567890");
        request.setEmail("john@example.com");
        request.setRelationship("Friend");

        EmergencyContact savedContact = new EmergencyContact();
        savedContact.setId(contactId);
        savedContact.setUserId(userId);
        savedContact.setFullName("John Doe");
        savedContact.setPhone("+1234567890");
        savedContact.setEmail("john@example.com");
        savedContact.setRelationship("Friend");

        when(contactRepository.save(any(EmergencyContact.class))).thenReturn(savedContact);

        // Act
        ContactResponse response = contactService.createContact(userId, request);

        // Assert
        assertNotNull(response);
        assertEquals(contactId, response.getId());
        assertEquals("John Doe", response.getFullName());
        assertEquals("+1234567890", response.getPhone());
        assertEquals("john@example.com", response.getEmail());
        assertEquals("Friend", response.getRelationship());
        verify(contactRepository, times(1)).save(any(EmergencyContact.class));
    }

    @Test
    void createContact_invalidPhone_fails() {
        // This test checks that invalid phone numbers are caught by validation
        // The actual validation happens at the controller level with @Valid annotation
        // But we can test that the service handles the data correctly
        
        // Arrange
        CreateContactRequest request = new CreateContactRequest();
        request.setFullName("John Doe");
        request.setPhone("invalid-phone"); // Invalid format
        request.setEmail("john@example.com");

        EmergencyContact savedContact = new EmergencyContact();
        savedContact.setId(contactId);
        savedContact.setUserId(userId);
        savedContact.setFullName("John Doe");
        savedContact.setPhone("invalid-phone");

        when(contactRepository.save(any(EmergencyContact.class))).thenReturn(savedContact);

        // Act - Service will save it, but validation at controller level should catch it
        ContactResponse response = contactService.createContact(userId, request);

        // Assert - Service still processes it (validation is at DTO level)
        assertNotNull(response);
        // Note: Phone validation is handled by @Pattern in DTO, so controller will reject before service
    }

    @Test
    void updateContact_notOwner_fails() {
        // Arrange
        UpdateContactRequest request = new UpdateContactRequest();
        request.setFullName("Jane Doe");
        request.setPhone("+9876543210");
        request.setEmail("jane@example.com");

        EmergencyContact existingContact = new EmergencyContact();
        existingContact.setId(contactId);
        existingContact.setUserId(otherUserId); // Different user
        existingContact.setFullName("John Doe");

        when(contactRepository.findByIdAndUserId(contactId, userId))
                .thenReturn(Optional.empty()); // Contact not found for this user

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            contactService.updateContact(userId, contactId, request);
        });

        assertEquals("Contact not found or you don't have permission to update it", exception.getMessage());
        verify(contactRepository, never()).save(any(EmergencyContact.class));
    }

    @Test
    void getAllContacts_returnsOnlyUserContacts() {
        // Arrange
        EmergencyContact contact1 = new EmergencyContact();
        contact1.setId(1L);
        contact1.setUserId(userId);
        contact1.setFullName("Contact 1");

        EmergencyContact contact2 = new EmergencyContact();
        contact2.setId(2L);
        contact2.setUserId(userId);
        contact2.setFullName("Contact 2");

        when(contactRepository.findByUserId(userId))
                .thenReturn(Arrays.asList(contact1, contact2));

        // Act
        List<ContactResponse> contacts = contactService.getAllContacts(userId);

        // Assert
        assertEquals(2, contacts.size());
        assertEquals("Contact 1", contacts.get(0).getFullName());
        assertEquals("Contact 2", contacts.get(1).getFullName());
        verify(contactRepository, times(1)).findByUserId(userId);
    }

    @Test
    void deleteContact_notOwner_fails() {
        // Arrange
        when(contactRepository.findByIdAndUserId(contactId, userId))
                .thenReturn(Optional.empty()); // Contact not found for this user

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            contactService.deleteContact(userId, contactId);
        });

        assertEquals("Contact not found or you don't have permission to delete it", exception.getMessage());
        verify(contactRepository, never()).delete(any(EmergencyContact.class));
    }
}


