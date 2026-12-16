package com.example.racetransport.transportationrequest.service;

import com.example.racetransport.common.exception.ForbiddenException;
import com.example.racetransport.common.exception.NotFoundException;
import com.example.racetransport.common.response.PageResponse;
import com.example.racetransport.common.service.CodeGenerator;
import com.example.racetransport.common.util.Countries;
import com.example.racetransport.common.util.Guard;
import com.example.racetransport.common.util.Money;
import com.example.racetransport.compliance.service.ComplianceService;
import com.example.racetransport.document.entity.DocumentReviewStatus;
import com.example.racetransport.document.repository.DocumentRepository;
import com.example.racetransport.horse.entity.Horse;
import com.example.racetransport.horse.entity.HorseStatus;
import com.example.racetransport.horse.entity.StallType;
import com.example.racetransport.horse.repository.HorseRepository;
import com.example.racetransport.horse.repository.StallTypeRepository;
import com.example.racetransport.notification.entity.NotificationType;
import com.example.racetransport.notification.service.NotificationService;
import com.example.racetransport.payment.entity.InvoiceStatus;
import com.example.racetransport.payment.repository.InvoiceRepository;
import com.example.racetransport.quotation.entity.QuoteType;
import com.example.racetransport.quotation.repository.QuoteRepository;
import com.example.racetransport.quotation.service.EstimateService;
import com.example.racetransport.security.UserPrincipal;
import com.example.racetransport.transportationrequest.dto.RequestDtos.ComplianceSummary;
import com.example.racetransport.transportationrequest.dto.RequestDtos.DecisionRequest;
import com.example.racetransport.transportationrequest.dto.RequestDtos.QuoteRef;
import com.example.racetransport.transportationrequest.dto.RequestDtos.RequestDetail;
import com.example.racetransport.transportationrequest.dto.RequestDtos.RequestHorseInput;
import com.example.racetransport.transportationrequest.dto.RequestDtos.RequestHorseResponse;
import com.example.racetransport.transportationrequest.dto.RequestDtos.RequestSummary;
import com.example.racetransport.transportationrequest.dto.RequestDtos.RequestUpsert;
import com.example.racetransport.transportationrequest.dto.RequestDtos.StatusHistoryResponse;
import com.example.racetransport.transportationrequest.dto.RequestDtos.TripRef;
import com.example.racetransport.transportationrequest.entity.MovementType;
import com.example.racetransport.transportationrequest.entity.RequestHorse;
import com.example.racetransport.transportationrequest.entity.RequestStatus;
import com.example.racetransport.transportationrequest.entity.TransportationRequest;
import com.example.racetransport.transportationrequest.repository.RequestHorseRepository;
import com.example.racetransport.transportationrequest.repository.RequestStatusHistoryRepository;
import com.example.racetransport.transportationrequest.repository.TransportationRequestRepository;
import com.example.racetransport.trip.repository.TransportationTripRepository;
import com.example.racetransport.user.entity.AppUser;
import com.example.racetransport.user.entity.Role;
import com.example.racetransport.user.repository.AppUserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RequestService {

    private static final Set<RequestStatus> CUSTOMER_ARCHIVABLE = EnumSet.of(
            RequestStatus.DRAFT, RequestStatus.CANCELLED, RequestStatus.REJECTED);

    private final TransportationRequestRepository requests;
    private final RequestHorseRepository requestHorses;
    private final RequestStatusHistoryRepository histories;
    private final HorseRepository horses;
    private final StallTypeRepository stallTypes;
    private final AppUserRepository users;
    private final QuoteRepository quotes;
    private final InvoiceRepository invoices;
    private final TransportationTripRepository trips;
    private final RequestAccess access;
    private final RequestWorkflow workflow;
    private final ComplianceService compliance;
    private final DocumentRepository documents;
    private final EstimateService estimates;
    private final NotificationService notifications;
    private final CodeGenerator codes;
    private final Clock clock;

    public RequestService(TransportationRequestRepository requests, RequestHorseRepository requestHorses,
                          RequestStatusHistoryRepository histories, HorseRepository horses,
                          StallTypeRepository stallTypes, AppUserRepository users, QuoteRepository quotes,
                          InvoiceRepository invoices, TransportationTripRepository trips, RequestAccess access,
                          RequestWorkflow workflow, ComplianceService compliance, DocumentRepository documents,
                          EstimateService estimates, NotificationService notifications, CodeGenerator codes, Clock clock) {
        this.requests = requests;
        this.requestHorses = requestHorses;
        this.histories = histories;
        this.horses = horses;
        this.stallTypes = stallTypes;
        this.users = users;
        this.quotes = quotes;
        this.invoices = invoices;
        this.trips = trips;
        this.access = access;
        this.workflow = workflow;
        this.compliance = compliance;
        this.documents = documents;
        this.estimates = estimates;
        this.notifications = notifications;
        this.codes = codes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<RequestSummary> list(UserPrincipal actor, Collection<RequestStatus> statuses, String q,
                                             int page, int size) {
        if (actor.isDriverEscort()) {
            throw new ForbiddenException("Tài xế / áp tải xem thông tin qua chuyến được giao");
        }
        Long customerId = actor.isCustomer() ? actor.getId() : null;
        EnumSet<RequestStatus> filter = statuses == null || statuses.isEmpty()
                ? EnumSet.allOf(RequestStatus.class) : EnumSet.copyOf(statuses);
        if (!actor.isCustomer()) {
            filter.remove(RequestStatus.DRAFT);
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        if (filter.isEmpty()) {
            return new PageResponse<>(List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0);
        }
        String query = q == null || q.isBlank() ? null : q.trim();
        var result = requests.search(customerId, filter, query, pageable);
        List<Long> ids = result.getContent().stream().map(TransportationRequest::getId).toList();
        Map<Long, List<RequestHorse>> horsesByRequest = ids.isEmpty() ? Map.of()
                : requestHorses.findByRequestIdIn(ids).stream()
                .collect(Collectors.groupingBy(link -> link.getRequest().getId()));
        return PageResponse.of(result, request -> toSummary(request, horsesByRequest.getOrDefault(request.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public RequestDetail get(UserPrincipal actor, Long id) {
        return toDetail(actor, access.loadVisible(actor, id));
    }

    @Transactional
    public RequestDetail create(UserPrincipal actor, RequestUpsert req) {
        if (!actor.isCustomer()) {
            throw new ForbiddenException("Chỉ khách hàng tạo yêu cầu vận chuyển");
        }
        validate(req);
        AppUser customer = users.getReferenceById(actor.getId());
        TransportationRequest request = new TransportationRequest();
        request.setCustomer(customer);
        request.setRequestNumber(codes.next(CodeGenerator.REQUEST));
        request.setStatus(RequestStatus.DRAFT);
        apply(request, req);
        requests.save(request);
        replaceHorses(actor, request, req.horses());
        workflow.recordCreation(request, customer);
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail update(UserPrincipal actor, Long id, RequestUpsert req) {
        TransportationRequest request = access.loadOwned(actor, id);
        Guard.state(!Boolean.TRUE.equals(request.getArchived()), "Yêu cầu đã được lưu trữ");
        Guard.state(RequestWorkflow.EDITABLE.contains(request.getStatus()),
                "Chỉ sửa được yêu cầu ở trạng thái Bản nháp hoặc Cần bổ sung thông tin");
        validate(req);
        apply(request, req);
        replaceHorses(actor, request, req.horses());
        return toDetail(actor, request);
    }

    @Transactional
    public void archive(UserPrincipal actor, Long id) {
        if (!actor.isCustomer() && !actor.isManager()) {
            throw new ForbiddenException("Chỉ khách hàng hoặc Logistics Manager được lưu trữ yêu cầu");
        }
        TransportationRequest request = access.loadVisible(actor, id);
        Guard.state(!Boolean.TRUE.equals(request.getArchived()), "Yêu cầu đã được lưu trữ");
        Set<RequestStatus> allowed = actor.isManager() ? RequestWorkflow.TERMINAL : CUSTOMER_ARCHIVABLE;
        Guard.state(allowed.contains(request.getStatus()), "Không thể lưu trữ yêu cầu ở trạng thái hiện tại");
        markArchived(request, LocalDateTime.now(clock));
    }

    @Transactional
    public int archiveFinished(UserPrincipal actor, int olderThanDays) {
        if (!actor.isManager()) {
            throw new ForbiddenException("Chỉ Logistics Manager được lưu trữ hàng loạt yêu cầu");
        }
        Guard.input(olderThanDays >= 0, "Số ngày không được âm");
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime cutoff = now.minusDays(olderThanDays);
        int count = 0;
        for (TransportationRequest request : requests.findByStatusInAndArchivedFalse(RequestWorkflow.TERMINAL)) {
            if (!request.getUpdatedAt().isAfter(cutoff)) {
                markArchived(request, now);
                count++;
            }
        }
        return count;
    }

    private void markArchived(TransportationRequest request, LocalDateTime now) {
        request.setArchived(true);
        request.setArchivedAt(now);
    }

    @Transactional
    public RequestDetail submit(UserPrincipal actor, Long id) {
        TransportationRequest request = access.loadOwned(actor, id);
        Guard.state(!Boolean.TRUE.equals(request.getArchived()), "Yêu cầu đã được lưu trữ");
        Guard.state(RequestWorkflow.canTransition(request.getStatus(), RequestStatus.SUBMITTED),
                "Chỉ gửi được bản nháp hoặc yêu cầu cần bổ sung thông tin");
        Guard.state(!request.getRequestedDepartureDate().isBefore(LocalDate.now(clock)),
                "Ngày khởi hành dự kiến đã qua, vui lòng cập nhật");
        List<RequestHorse> links = requestHorses.findByRequestIdFetch(id);
        Guard.state(!links.isEmpty(), "Yêu cầu chưa có ngựa nào");
        for (RequestHorse link : links) {
            Horse horse = link.getHorse();
            Guard.state(horse.getOwner().getId().equals(actor.getId()) && horse.getStatus() == HorseStatus.ACTIVE,
                    "Ngựa không còn thuộc tài khoản hoặc không sẵn sàng vận chuyển");
            Guard.state(Boolean.TRUE.equals(link.getStallType().getActive()), "Loại chuồng không còn khả dụng");
        }

        boolean resubmit = request.getStatus() == RequestStatus.INFORMATION_REQUIRED;
        AppUser customer = request.getCustomer();
        workflow.transition(request, RequestStatus.SUBMITTED, customer,
                resubmit ? "Khách hàng gửi lại sau khi bổ sung" : "Khách hàng gửi yêu cầu");
        compliance.generateChecklist(request, customer);
        estimates.generateEstimate(request, customer);
        notifications.notifyRole(Role.TRANSPORT_SPECIALIST, NotificationType.ACTION_REQUIRED,
                (resubmit ? "Yêu cầu được gửi lại: " : "Yêu cầu mới cần rà soát: ") + request.getRequestNumber(),
                "Khách hàng " + customer.getFullName() + " đã gửi yêu cầu vận chuyển "
                        + Countries.name(request.getOriginCountry()) + " → " + Countries.name(request.getDestinationCountry()) + ".",
                NotificationService.REF_REQUEST, id);
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail cancel(UserPrincipal actor, Long id, DecisionRequest body) {
        if (!actor.isCustomer() && !actor.isManager()) {
            throw new ForbiddenException("Chỉ khách hàng hoặc Logistics Manager được hủy yêu cầu");
        }
        TransportationRequest request = access.loadVisible(actor, id);
        Guard.state(!Boolean.TRUE.equals(request.getArchived()), "Yêu cầu đã được lưu trữ");
        String note = noteOr(body, "Hủy yêu cầu");
        workflow.transition(request, RequestStatus.CANCELLED, users.getReferenceById(actor.getId()), note);
        request.setLastDecisionNote(note);
        estimates.closeOpenQuotes(request);
        if (actor.isManager()) {
            notifications.notify(request.getCustomer(), NotificationType.WARNING,
                    "Yêu cầu " + request.getRequestNumber() + " đã bị hủy", note, NotificationService.REF_REQUEST, id);
        } else if (request.getSubmittedAt() != null) {
            notifications.notifyRole(Role.LOGISTICS_MANAGER, NotificationType.INFO,
                    "Khách hàng hủy yêu cầu " + request.getRequestNumber(), note, NotificationService.REF_REQUEST, id);
        }
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail startDocumentReview(UserPrincipal actor, Long id) {
        TransportationRequest request = loadForReview(actor, id, Role.TRANSPORT_SPECIALIST);
        workflow.transition(request, RequestStatus.UNDER_DOCUMENT_REVIEW, users.getReferenceById(actor.getId()),
                "Bắt đầu rà soát tài liệu");
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail completeDocumentReview(UserPrincipal actor, Long id, DecisionRequest body) {
        TransportationRequest request = loadForReview(actor, id, Role.TRANSPORT_SPECIALIST);
        checkPendingDocuments(id);
        workflow.transition(request, RequestStatus.COMPLIANCE_REVIEW, users.getReferenceById(actor.getId()),
                noteOr(body, "Hoàn tất rà soát tài liệu"));
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail completeCompliance(UserPrincipal actor, Long id, DecisionRequest body) {
        TransportationRequest request = loadForReview(actor, id, Role.TRANSPORT_SPECIALIST);
        checkCompliance(id);
        workflow.transition(request, RequestStatus.PENDING_MANAGER_APPROVAL, users.getReferenceById(actor.getId()),
                noteOr(body, "Hồ sơ tuân thủ đầy đủ"));
        notifications.notifyRole(Role.LOGISTICS_MANAGER, NotificationType.ACTION_REQUIRED,
                "Chờ phê duyệt: " + request.getRequestNumber(), "Hồ sơ tuân thủ đã đầy đủ, cần quyết định phê duyệt.",
                NotificationService.REF_REQUEST, id);
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail requestInformation(UserPrincipal actor, Long id, DecisionRequest body) {
        TransportationRequest request = loadForReview(actor, id, Role.TRANSPORT_SPECIALIST, Role.LOGISTICS_MANAGER);
        Guard.state(canRequestInformation(actor, request.getStatus()), "Yêu cầu không còn ở bước rà soát của bạn");
        String note = noteOr(body, "");
        Guard.input(!note.isEmpty(), "Cần ghi rõ thông tin hoặc tài liệu cần bổ sung");
        workflow.transition(request, RequestStatus.INFORMATION_REQUIRED, users.getReferenceById(actor.getId()), note);
        request.setLastDecisionNote(note);
        notifications.notify(request.getCustomer(), NotificationType.ACTION_REQUIRED,
                "Cần bổ sung thông tin cho " + request.getRequestNumber(), note, NotificationService.REF_REQUEST, id);
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail approve(UserPrincipal actor, Long id, DecisionRequest body) {
        TransportationRequest request = loadForReview(actor, id, Role.LOGISTICS_MANAGER);
        Guard.state(request.getStatus() == RequestStatus.PENDING_MANAGER_APPROVAL,
                "Yêu cầu chưa được chuyển cho quản lý phê duyệt");
        // Tài liệu và checklist có thể thay đổi sau khi chuyên viên chuyển hồ sơ.
        checkCompliance(id);
        String note = noteOr(body, "Phê duyệt yêu cầu");
        workflow.transition(request, RequestStatus.APPROVED, users.getReferenceById(actor.getId()), note);
        request.setLastDecisionNote(note);
        notifications.notify(request.getCustomer(), NotificationType.SUCCESS,
                "Yêu cầu " + request.getRequestNumber() + " đã được phê duyệt",
                "Báo giá cuối sẽ được gửi sau khi đội vận hành xác nhận chi phí.",
                NotificationService.REF_REQUEST, id);
        return toDetail(actor, request);
    }

    @Transactional
    public RequestDetail reject(UserPrincipal actor, Long id, DecisionRequest body) {
        TransportationRequest request = loadForReview(actor, id, Role.LOGISTICS_MANAGER);
        String note = noteOr(body, "");
        Guard.input(!note.isEmpty(), "Cần ghi lý do từ chối");
        workflow.transition(request, RequestStatus.REJECTED, users.getReferenceById(actor.getId()), note);
        request.setLastDecisionNote(note);
        estimates.closeOpenQuotes(request);
        notifications.notify(request.getCustomer(), NotificationType.WARNING,
                "Yêu cầu " + request.getRequestNumber() + " bị từ chối", note, NotificationService.REF_REQUEST, id);
        return toDetail(actor, request);
    }

    private boolean canRequestInformation(UserPrincipal actor, RequestStatus status) {
        return RequestWorkflow.canTransition(status, RequestStatus.INFORMATION_REQUIRED)
                && (actor.isManager() || (actor.isSpecialist() && status != RequestStatus.PENDING_MANAGER_APPROVAL));
    }

    private TransportationRequest loadForReview(UserPrincipal actor, Long id, Role... roles) {
        if (!List.of(roles).contains(actor.getRole())) {
            throw new ForbiddenException("Bạn không có quyền thực hiện thao tác thẩm định này");
        }
        TransportationRequest request = access.loadVisible(actor, id);
        Guard.state(!Boolean.TRUE.equals(request.getArchived()), "Yêu cầu đã được lưu trữ");
        return request;
    }

    private long pendingDocuments(Long id) {
        return documents.countByRequestIdAndReviewStatus(id, DocumentReviewStatus.PENDING_REVIEW);
    }

    private void checkPendingDocuments(Long id) {
        long pending = pendingDocuments(id);
        Guard.state(pending == 0, "Còn " + pending + " tài liệu chờ rà soát");
    }

    private void checkCompliance(Long id) {
        checkPendingDocuments(id);
        ComplianceSummary summary = compliance.summary(id);
        Guard.state(summary.total() > 0, "Yêu cầu chưa có checklist tuân thủ bắt buộc");
        Guard.state(summary.complete(), "Còn " + (summary.total() - summary.approved())
                + " mục bắt buộc chưa được duyệt hoặc miễn trừ");
    }

    private String noteOr(DecisionRequest body, String fallback) {
        return body == null || body.note() == null || body.note().isBlank() ? fallback : body.note().strip();
    }

    private void validate(RequestUpsert req) {
        Guard.input(Countries.isSupported(req.originCountry()), "Quốc gia đi không được hỗ trợ");
        Guard.input(Countries.isSupported(req.destinationCountry()), "Quốc gia đến không được hỗ trợ");
        Guard.input(!req.requestedDepartureDate().isBefore(LocalDate.now(clock)),
                "Ngày khởi hành dự kiến phải từ hôm nay trở đi");
        if (req.movementType() == MovementType.TEMPORARY) {
            Guard.input(req.returnDate() != null, "Di chuyển tạm thời cần ngày quay về dự kiến");
        }
        if (req.returnDate() != null) {
            Guard.input(req.returnDate().isAfter(req.requestedDepartureDate()), "Ngày quay về phải sau ngày khởi hành");
        }
        Set<Long> seen = new HashSet<>();
        for (RequestHorseInput input : req.horses()) {
            Guard.input(seen.add(input.horseId()), "Một ngựa bị chọn hai lần");
        }
    }

    private void apply(TransportationRequest request, RequestUpsert req) {
        request.setOriginCountry(req.originCountry());
        request.setOriginAddress(req.originAddress().trim());
        request.setDestinationCountry(req.destinationCountry());
        request.setDestinationAddress(req.destinationAddress().trim());
        request.setRequestedDepartureDate(req.requestedDepartureDate());
        request.setReturnDate(req.movementType() == MovementType.TEMPORARY ? req.returnDate() : null);
        request.setMovementType(req.movementType());
        request.setPurpose(req.purpose());
        request.setTransportMode(req.transportMode());
        request.setCurrency(req.currency() == null ? "USD" : req.currency());
        request.setSpecialRequirements(req.specialRequirements());
        request.setNotes(req.notes());
    }

    private void replaceHorses(UserPrincipal actor, TransportationRequest request, List<RequestHorseInput> inputs) {
        List<RequestHorse> replacement = new ArrayList<>();
        BigDecimal total = Money.zero();
        for (RequestHorseInput input : inputs) {
            Horse horse = horses.findById(input.horseId())
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy ngựa #" + input.horseId()));
            if (!horse.getOwner().getId().equals(actor.getId())) {
                throw new ForbiddenException("Ngựa không thuộc tài khoản của bạn");
            }
            Guard.input(horse.getStatus() == HorseStatus.ACTIVE, "Ngựa không ở trạng thái sẵn sàng vận chuyển");
            StallType stall = stallTypes.findById(input.stallTypeId())
                    .filter(value -> Boolean.TRUE.equals(value.getActive()))
                    .orElseThrow(() -> new NotFoundException("Loại chuồng không hợp lệ"));
            RequestHorse link = new RequestHorse();
            link.setRequest(request);
            link.setHorse(horse);
            link.setStallType(stall);
            link.setDeclaredValue(Money.of(input.declaredValue()));
            link.setNotes(input.notes());
            replacement.add(link);
            total = total.add(link.getDeclaredValue());
        }
        requestHorses.deleteByRequestId(request.getId());
        requestHorses.flush();
        requestHorses.saveAll(replacement);
        request.setDeclaredValueTotal(total);
    }

    private RequestSummary toSummary(TransportationRequest request, List<RequestHorse> links) {
        return new RequestSummary(request.getId(), request.getRequestNumber(), request.getCustomer().getId(),
                request.getCustomer().getFullName(), request.getOriginCountry(), request.getOriginAddress(),
                request.getDestinationCountry(), request.getDestinationAddress(), request.getRequestedDepartureDate(),
                request.getMovementType(), request.getPurpose(), request.getTransportMode(), request.getStatus(),
                links.size(), links.stream().map(link -> link.getHorse().getRegisteredName()).toList(),
                request.getDeclaredValueTotal(), request.getCurrency(), request.getCreatedAt(), request.getSubmittedAt());
    }

    private RequestDetail toDetail(UserPrincipal actor, TransportationRequest request) {
        Long id = request.getId();
        List<RequestHorseResponse> horseList = requestHorses.findByRequestIdFetch(id).stream()
                .map(link -> new RequestHorseResponse(link.getId(), link.getHorse().getId(),
                        link.getHorse().getRegisteredName(), link.getHorse().getMicrochipNumber(),
                        link.getHorse().getPassportNumber(), link.getHorse().getBreed(), link.getStallType().getId(),
                        link.getStallType().getCode(), link.getStallType().getName(), link.getStallType().getWidthCm(),
                        link.getStallType().getSurcharge(), link.getDeclaredValue(), link.getNotes()))
                .toList();
        List<StatusHistoryResponse> history = histories.findByRequestIdOrderByChangedAtAscIdAsc(id).stream()
                .map(entry -> new StatusHistoryResponse(entry.getFromStatus(), entry.getToStatus(),
                        entry.getChangedBy().getFullName(), entry.getChangedBy().getRole(), entry.getNote(), entry.getChangedAt()))
                .toList();
        QuoteRef estimate = quotes.findFirstByRequestIdAndQuoteTypeOrderByVersionNoDesc(id, QuoteType.ESTIMATE)
                .map(quote -> new QuoteRef(quote.getId(), quote.getQuoteNumber(), quote.getVersionNo(), quote.getStatus(),
                        quote.getTotalAmount(), quote.getCurrency())).orElse(null);
        QuoteRef latest = quotes.findFirstByRequestIdAndQuoteTypeOrderByVersionNoDesc(id, QuoteType.FINAL)
                .filter(quote -> !actor.isCustomer() || quote.getSentAt() != null)
                .map(quote -> new QuoteRef(quote.getId(), quote.getQuoteNumber(), quote.getVersionNo(), quote.getStatus(),
                        quote.getTotalAmount(), quote.getCurrency())).orElse(null);
        Long invoiceId = invoices.findFirstByRequestIdAndStatusNotOrderByIdDesc(id, InvoiceStatus.CANCELLED)
                .map(invoice -> invoice.getId()).orElse(null);
        List<TripRef> tripRefs = trips.findByRequestIdOrderByPlannedDepartureAsc(id).stream()
                .map(trip -> new TripRef(trip.getId(), trip.getTripNumber(), trip.getStatus(), trip.getPlannedDeparture()))
                .toList();
        ComplianceSummary checklist = compliance.summary(id);
        AppUser customer = request.getCustomer();
        return new RequestDetail(id, request.getRequestNumber(), customer.getId(), customer.getFullName(),
                customer.getEmail(), customer.getPhone(), request.getOriginCountry(), request.getOriginAddress(),
                request.getDestinationCountry(), request.getDestinationAddress(), request.getRequestedDepartureDate(),
                request.getReturnDate(), request.getMovementType(), request.getPurpose(), request.getTransportMode(),
                request.getDeclaredValueTotal(), request.getCurrency(), request.getSpecialRequirements(), request.getNotes(),
                request.getStatus(), request.getLastDecisionNote(), request.getCreatedAt(), request.getSubmittedAt(),
                request.getApprovedAt(), request.getCompletedAt(), horseList, history, checklist, estimate, latest,
                invoiceId, tripRefs, allowedActions(actor, request, checklist));
    }

    private List<String> allowedActions(UserPrincipal actor, TransportationRequest request, ComplianceSummary checklist) {
        List<String> actions = new ArrayList<>();
        if (Boolean.TRUE.equals(request.getArchived())) {
            return actions;
        }
        boolean owner = access.isOwner(actor, request);
        if (owner) {
            if (RequestWorkflow.EDITABLE.contains(request.getStatus())) {
                actions.add("EDIT");
                actions.add("SUBMIT");
                actions.add("UPLOAD_DOCUMENT");
            } else if (RequestWorkflow.IN_REVIEW.contains(request.getStatus())) {
                actions.add("UPLOAD_DOCUMENT");
            }
        }
        RequestStatus status = request.getStatus();
        if (actor.isSpecialist()) {
            if (status == RequestStatus.SUBMITTED) {
                actions.add("START_REVIEW");
            }
            if (status == RequestStatus.UNDER_DOCUMENT_REVIEW && pendingDocuments(request.getId()) == 0) {
                actions.add("COMPLETE_DOCUMENT_REVIEW");
            }
            if (status == RequestStatus.COMPLIANCE_REVIEW && checklist.complete()
                    && pendingDocuments(request.getId()) == 0) {
                actions.add("COMPLETE_COMPLIANCE");
            }
        }
        if (canRequestInformation(actor, status)) {
            if (actor.isSpecialist()) {
                actions.add("REVIEW_DOCUMENTS");
            }
            actions.add("REQUEST_INFORMATION");
        }
        if (actor.isManager()) {
            if (status == RequestStatus.PENDING_MANAGER_APPROVAL && checklist.complete()
                    && pendingDocuments(request.getId()) == 0) {
                actions.add("APPROVE");
            }
            if (RequestWorkflow.canTransition(status, RequestStatus.REJECTED)) {
                actions.add("REJECT");
            }
            if (status == RequestStatus.APPROVED || status == RequestStatus.QUOTE_SENT
                    || status == RequestStatus.QUOTE_REJECTED) {
                actions.add("BUILD_QUOTE");
            }
        }
        if ((owner || actor.isManager()) && RequestWorkflow.canTransition(status, RequestStatus.CANCELLED)) {
            actions.add("CANCEL");
        }
        return actions;
    }
}
