# Code flow architecture

```mermaid
flowchart TD
    Client[REST client] --> API[Spring Boot API]
    API --> MaidController[MaidController]
    API --> BookingController[BookingController]

    MaidController --> MaidService[MaidService]
    MaidService --> SearchFilters[Maid search filters]
    MaidService --> MaidRepo[MaidRepository]
    MaidService --> BookingRepo[BookingRepository]

    BookingController --> BookingService[BookingService]
    BookingController --> PaymentService[PaymentService]
    BookingController --> CancellationService[CancellationService]
    BookingService --> BookingStrategies[Booking type strategies]
    BookingService --> MaidRepo
    BookingService --> BookingRepo

    PaymentService --> PaymentProcessor[Payment method processors]
    PaymentService --> Pricing[PricingStrategy]
    PaymentService --> PaymentGateway[PaymentGateway]
    PaymentService --> PaymentRepo[PaymentRepository]
    CancellationService --> CancellationPolicy[CancellationPolicy]
    CancellationService --> PaymentService
    CancellationService --> BookingRepo

    MaidRepo --> InMemory[(In-memory data)]
    BookingRepo --> InMemory
    PaymentRepo --> InMemory
    PaymentGateway --> MockGateway[Mock payment gateway]
```

Code is organized by layer: controllers live in `controller`, request/response DTOs in `controller.request` and `controller.response`, application services and strategies in `service`, search filters in `service.filters`, and payment gateway/pricing adapters in `service.payment`. Repository interfaces and in-memory implementations are in `dao`, entities are in `domain.model`, enums are in `domain.enums`, and custom exceptions are in `exception`. Spring Boot wires controllers to services and DAO interfaces; the current DAO and payment gateway implementations are in-memory/mock adapters.

## Booking lifecycle

```mermaid
flowchart TD
    Client[REST client] --> Create[Create booking request]
    Create --> Controller[BookingController]
    Controller --> Strategy[Resolve booking type strategy]
    Strategy --> Service[BookingService]
    Service --> Availability{Maid available?}
    Availability -- No --> Reject[Reject booking]
    Availability -- Yes --> Save[Save confirmed booking]
    Save --> PayRequest[Payment request]
    PayRequest --> Payment[PaymentService]
    Payment --> Charge[Payment processor and pricing]
    Charge --> Gateway[MockPaymentGateway]
    Gateway --> Paid[Record payment]
    Paid --> CancelRequest[Optional cancellation request]
    CancelRequest --> Cancel[CancellationService]
    Cancel --> Policy[Apply cancellation policy]
    Policy --> Refund[Refund through PaymentService]
    Refund --> Gateway
    Refund --> Update[Update booking status]
    Reject --> Client
    Update --> Client
```
