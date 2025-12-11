package com.swiftaid.contact;

import com.swiftaid.contact.dto.ContactResponse;
import com.swiftaid.contact.dto.CreateContactRequest;
import com.swiftaid.contact.dto.UpdateContactRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmergencyContactService {
    private final EmergencyContactRepository contactRepository;

    public EmergencyContactService(EmergencyContactRepository contactRepository) {
        this.contactRepository = contactRepository;
    }

    @Transactional
    public ContactResponse createContact(Long userId, CreateContactRequest request) {
        // Check max 3 contacts limit
        long contactCount = contactRepository.findByUserId(userId).size();
        if (contactCount >= 3) {
            throw new IllegalArgumentException("Maximum of 3 emergency contacts allowed. Please delete a contact before adding a new one.");
        }

        EmergencyContact contact = new EmergencyContact(
                userId,
                request.getFullName().trim(),
                request.getPhone().trim(),
                request.getEmail() != null ? request.getEmail().trim() : null,
                request.getRelationship() != null ? request.getRelationship().trim() : null
        );

        EmergencyContact saved = contactRepository.save(contact);
        return toResponse(saved);
    }

    public List<ContactResponse> getAllContacts(Long userId) {
        List<EmergencyContact> contacts = contactRepository.findByUserId(userId);
        return contacts.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ContactResponse updateContact(Long userId, Long contactId, UpdateContactRequest request) {
        EmergencyContact contact = contactRepository.findByIdAndUserId(contactId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Contact not found or you don't have permission to update it"));

        contact.setFullName(request.getFullName().trim());
        contact.setPhone(request.getPhone().trim());
        contact.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
        contact.setRelationship(request.getRelationship() != null ? request.getRelationship().trim() : null);

        EmergencyContact updated = contactRepository.save(contact);
        return toResponse(updated);
    }

    @Transactional
    public void deleteContact(Long userId, Long contactId) {
        EmergencyContact contact = contactRepository.findByIdAndUserId(contactId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Contact not found or you don't have permission to delete it"));

        contactRepository.delete(contact);
    }

    private ContactResponse toResponse(EmergencyContact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getFullName(),
                contact.getPhone(),
                contact.getEmail(),
                contact.getRelationship(),
                contact.getCreatedAt()
        );
    }
}

