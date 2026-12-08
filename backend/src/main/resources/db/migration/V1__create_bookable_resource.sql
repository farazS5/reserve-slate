CREATE TABLE bookable_resource (
    resource_key text PRIMARY KEY CHECK (resource_key ~ '[^[:space:]]'),
    display_name text NOT NULL CHECK (display_name ~ '[^[:space:]]')
);
