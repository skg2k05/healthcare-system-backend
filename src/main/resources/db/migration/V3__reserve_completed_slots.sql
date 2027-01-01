-- Completed visits still occupy their original slot. Only cancellations release it.
DROP INDEX one_active_booking;
CREATE UNIQUE INDEX reserved_slot ON appointment(doctor_id, appointment_date) WHERE status <> 'CANCELLED';
