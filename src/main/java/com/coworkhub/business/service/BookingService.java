package com.coworkhub.business.service;

import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.persistence.entity.BookingStatus;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {
    BookingResponse create(BookingRequest request, Long memberId);
    BookingResponse findById(Long id);
    List<BookingResponse> search(Long memberId, Long roomId, LocalDate date, BookingStatus status);
    BookingResponse addService(Long bookingId, BookingServiceRequest request);
    BookingResponse removeService(Long bookingId, Long serviceId);
    BookingResponse confirm(Long id);
    BookingResponse cancel(Long id);
    BookingResponse complete(Long id);
}
