package com.example.racetransport.transportationrequest.service;

import com.example.racetransport.common.exception.ForbiddenException;
import com.example.racetransport.common.exception.NotFoundException;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.trip.repository.TripStaffAssignmentRepository;
import org.springframework.stereotype.Component;

@Component
public class RequestAccess {

    private final TransportationRequestRepository requests;
    private final TripStaffAssignmentRepository assignments;

    public RequestAccess(TransportationRequestRepository requests, TripStaffAssignmentRepository assignments) {
        this.requests = requests;
        this.assignments = assignments;
    }

    public TransportationRequest load(Long id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu vận chuyển"));
    }

    public TransportationRequest loadVisible(UserPrincipal actor, Long id) {
        TransportationRequest request = load(id);
        if (!canView(actor, request)) {
            throw new ForbiddenException("Bạn không có quyền truy cập yêu cầu này");
        }
        return request;
    }

    public TransportationRequest loadOwned(UserPrincipal actor, Long id) {
        TransportationRequest request = load(id);
        if (!isOwner(actor, request)) {
            throw new ForbiddenException("Chỉ khách hàng sở hữu yêu cầu mới được thực hiện thao tác này");
        }
        return request;
    }

    public boolean isOwner(UserPrincipal actor, TransportationRequest request) {
        return actor.isCustomer() && request.getCustomer().getId().equals(actor.getId());
    }

    public boolean canView(UserPrincipal actor, TransportationRequest request) {
        if (actor.isCustomer()) {
            return isOwner(actor, request);
        }
        if (request.getStatus() == RequestStatus.DRAFT) {
            return false;
        }
        if (actor.isDriverEscort()) {
            return assignments.existsByTripRequestIdAndStaffId(request.getId(), actor.getId());
        }
        return true;
    }
}
