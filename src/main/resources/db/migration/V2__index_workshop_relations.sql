CREATE INDEX IF NOT EXISTS cars_owner_idx ON cars (owner_id);
CREATE INDEX IF NOT EXISTS service_orders_client_created_idx ON service_orders (client_id, created_at DESC);
CREATE INDEX IF NOT EXISTS service_orders_car_idx ON service_orders (car_id);
CREATE INDEX IF NOT EXISTS service_orders_requested_service_idx ON service_orders (requested_service_id);
CREATE INDEX IF NOT EXISTS order_services_order_idx ON order_services (service_order_id);
CREATE INDEX IF NOT EXISTS order_services_catalog_idx ON order_services (completed_services_id);
