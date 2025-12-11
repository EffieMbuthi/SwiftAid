package com.swiftaid.emergency;

import com.swiftaid.contact.EmergencyContact;
import com.swiftaid.contact.EmergencyContactRepository;
import com.swiftaid.emergency.dto.CreateEmergencyRequest;
import com.swiftaid.emergency.dto.EmergencyResponse;
import com.swiftaid.emergency.dto.EmergencyStatusResponse;
import com.swiftaid.model.User;
import com.swiftaid.repository.UserRepository;
import com.swiftaid.service.EmailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class EmergencyService {
    private final EmergencyRepository emergencyRepository;
    private final EmergencyContactRepository contactRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final EmergencyAssignmentRepository assignmentRepository;

    public EmergencyService(EmergencyRepository emergencyRepository,
                           EmergencyContactRepository contactRepository,
                           UserRepository userRepository,
                           EmailService emailService,
                           EmergencyAssignmentRepository assignmentRepository) {
        this.emergencyRepository = emergencyRepository;
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public EmergencyResponse createEmergency(Long userId, CreateEmergencyRequest request) {
        // Validate emergency type
        String emergencyType = request.getEmergencyType().toLowerCase().trim();
        if (!isValidEmergencyType(emergencyType)) {
            throw new IllegalArgumentException("Invalid emergency type. Must be: fire, police, medical, or other");
        }

        // Auto-categorize the emergency
        String autoCategory = categorizeEmergency(emergencyType, request.getDescription());

        // Create emergency record
        Emergency emergency = new Emergency(
                userId,
                emergencyType,
                autoCategory,
                request.getDescription() != null ? request.getDescription().trim() : null,
                request.getLatitude(),
                request.getLongitude()
        );

        Emergency saved = emergencyRepository.save(emergency);

        // Get user information
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String userName = user.getFirstName() + " " + user.getLastName();

        // Send notifications to emergency contacts
        sendNotificationsToContacts(userId, userName, autoCategory, request.getDescription(),
                request.getLatitude(), request.getLongitude());

        // Send notifications to responders
        sendNotificationsToResponders(autoCategory, request.getDescription(),
                request.getLatitude(), request.getLongitude(), saved.getId());

        // Log the event
        System.out.println("==========================================");
        System.out.println("EMERGENCY ALERT CREATED");
        System.out.println("==========================================");
        System.out.println("User: " + userName + " (" + user.getEmail() + ")");
        System.out.println("Type: " + emergencyType);
        System.out.println("Category: " + autoCategory);
        System.out.println("Description: " + request.getDescription());
        System.out.println("Location: " + request.getLatitude() + ", " + request.getLongitude());
        System.out.println("Emergency ID: " + saved.getId());
        System.out.println("==========================================");

        return toResponse(saved);
    }

    private boolean isValidEmergencyType(String type) {
        return "fire".equals(type) || "police".equals(type) || 
               "medical".equals(type) || "accident".equals(type) ||
               "personal safety".equals(type) || "other".equals(type);
    }

    private String categorizeEmergency(String emergencyType, String description) {
        // If type is already specific, categorize it
        if ("fire".equals(emergencyType)) {
            return "fire";
        }
        if ("police".equals(emergencyType)) {
            return "police";
        }
        if ("medical".equals(emergencyType)) {
            return "medical";
        }
        if ("accident".equals(emergencyType)) {
            // Accidents typically need medical attention, but could also need police
            // Analyze description to determine if it's traffic-related (police) or injury-related (medical)
            if (description != null) {
                String desc = description.toLowerCase();
                // Traffic/car accident keywords suggest police involvement
                if (desc.matches(".*\\b(car|vehicle|traffic|road|crash|collision|hit|drunk|driving|driver)\\b.*")) {
                    return "police";
                }
            }
            // Default accidents to medical (injuries are common)
            return "medical";
        }
        if ("personal safety".equals(emergencyType)) {
            // Personal safety issues typically need police/security
            return "police";
        }

        // For "other" type, analyze description keywords
        if ("other".equals(emergencyType) && description != null) {
            String desc = description.toLowerCase();
            
            // Medical keywords
            if (desc.matches(".*\\b(heart|chest|pain|breath|asthma|stroke|seizure|unconscious|bleeding|wound|injury|ambulance|hospital|doctor|medical|sick|ill|dizzy|faint|nausea|vomit|fever|choke|drown|poison|overdose)\\b.*")) {
                return "medical";
            }
            
            // Fire keywords
            if (desc.matches(".*\\b(fire|smoke|burn|flame|blaze|explosion|gas leak|electrical|spark|arson)\\b.*")) {
                return "fire";
            }
            
            // Police keywords
            if (desc.matches(".*\\b(theft|robbery|burglary|assault|fight|violence|threat|weapon|gun|knife|attack|abuse|harassment|stolen|missing|suspicious|police|security|break|intruder|danger|unsafe|accident|car|vehicle|traffic|crash|collision)\\b.*")) {
                return "police";
            }
        }

        // Default to medical if uncertain
        return "medical";
    }

    private void sendNotificationsToContacts(Long userId, String userName, String emergencyType,
                                             String description, Double latitude, Double longitude) {
        List<EmergencyContact> contacts = contactRepository.findByUserId(userId);
        
        for (EmergencyContact contact : contacts) {
            if (contact.getEmail() != null && !contact.getEmail().trim().isEmpty()) {
                emailService.sendEmergencyAlertToContact(
                        contact.getEmail(),
                        userName,
                        emergencyType,
                        description,
                        latitude,
                        longitude
                );
            }
        }
    }

    private void sendNotificationsToResponders(String category, String description,
                                               Double latitude, Double longitude, Long emergencyId) {
        // Get all responders of the matching category
        // Note: In a production system, you might want to filter responders by category/specialization
        // For now, we notify all verified responders
        List<User> allUsers = userRepository.findAll();
        List<User> responders = allUsers.stream()
                .filter(user -> {
                    if (user.getRole() == null || user.getRole().getName() == null) {
                        return false;
                    }
                    String role = user.getRole().getName().name();
                    return "RESPONDER".equals(role) && Boolean.TRUE.equals(user.getIsVerified());
                })
                .collect(Collectors.toList());

        for (User responder : responders) {
            if (responder.getEmail() != null && !responder.getEmail().trim().isEmpty()) {
                emailService.sendEmergencyAlertToResponder(
                        responder.getEmail(),
                        category,
                        description,
                        latitude,
                        longitude,
                        emergencyId
                );
            }
        }
    }

    public List<EmergencyResponse> getUserEmergencies(Long userId) {
        List<Emergency> emergencies = emergencyRepository.findByUserId(userId);
        return emergencies.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public EmergencyStatusResponse getEmergencyStatus(Long emergencyId, Long userId) {
        Emergency emergency = emergencyRepository.findById(emergencyId)
                .orElseThrow(() -> new IllegalArgumentException("Emergency not found"));
        
        // Verify user owns this emergency
        if (!emergency.getUserId().equals(userId)) {
            throw new IllegalArgumentException("You do not have access to this emergency");
        }
        
        EmergencyStatusResponse response = new EmergencyStatusResponse();
        response.setId(emergency.getId());
        response.setStatus(emergency.getStatus().name());
        response.setLatitude(emergency.getLatitude());
        response.setLongitude(emergency.getLongitude());
        
        // Check if responder has accepted
        Optional<EmergencyAssignment> assignment = assignmentRepository.findByEmergencyId(emergencyId);
        if (assignment.isPresent()) {
            EmergencyAssignment assignmentObj = assignment.get();
            response.setAssignmentId(assignmentObj.getId());
            
            User responder = userRepository.findById(assignmentObj.getResponderId()).orElse(null);
            if (responder != null) {
                response.setHasResponder(true);
                response.setResponderId(assignmentObj.getResponderId());
                response.setResponderName(responder.getFirstName() + " " + responder.getLastName());
                
                // Get responder's phone - use phoneNumber field if available, otherwise from contacts
                String responderPhone = responder.getPhoneNumber();
                if (responderPhone == null || responderPhone.trim().isEmpty()) {
                    List<EmergencyContact> responderContacts = contactRepository.findByUserId(responder.getId());
                    responderPhone = responderContacts.isEmpty() ? responder.getEmail() : responderContacts.get(0).getPhone();
                }
                response.setResponderPhone(responderPhone);
                response.setResponderEmail(responder.getEmail());
                
                // In a real system, you'd get responder's current location from a location tracking service
                // For now, we'll return null and the frontend can simulate or request location
                response.setResponderLatitude(null);
                response.setResponderLongitude(null);
            }
        } else {
            response.setHasResponder(false);
        }
        
        return response;
    }

    private EmergencyResponse toResponse(Emergency emergency) {
        EmergencyResponse response = new EmergencyResponse(
                emergency.getId(),
                emergency.getUserId(),
                emergency.getEmergencyType(),
                emergency.getAutoCategory(),
                emergency.getDescription(),
                emergency.getLatitude(),
                emergency.getLongitude(),
                emergency.getStatus().name(),
                emergency.getCreatedAt(),
                emergency.getCompletedAt()
        );
        
        // Add assignment details if available
        Optional<EmergencyAssignment> assignment = assignmentRepository.findByEmergencyId(emergency.getId());
        if (assignment.isPresent()) {
            EmergencyAssignment assignmentObj = assignment.get();
            response.setAssignmentId(assignmentObj.getId());
            response.setResponderId(assignmentObj.getResponderId());
            
            User responder = userRepository.findById(assignmentObj.getResponderId()).orElse(null);
            if (responder != null) {
                response.setResponderName(responder.getFirstName() + " " + responder.getLastName());
            }
        }
        
        return response;
    }
}

