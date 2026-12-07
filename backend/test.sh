#!/bin/bash

set -e

cd "$(dirname "$0")"

# Check environment file

if [ ! -f .env ]; then
    echo "Error: .env file not found."
    exit 1
fi

# Load environment variables

set -a
source .env
set +a

# Validate required environment variables

: "${DB_USERNAME:?Error: DB_USERNAME is missing}"
: "${DB_PASSWORD:?Error: DB_PASSWORD is missing}"
: "${JWT_SECRET:?Error: JWT_SECRET is missing}"

# Force dedicated test database

export SPRING_PROFILES_ACTIVE=test
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/tradex_test_db

# Disable Flyway clean for safety

export SPRING_FLYWAY_CLEAN_DISABLED=true

echo "========================================"
echo "       TradeX Backend Test Suite"
echo "========================================"

echo "Active Profile: test"
echo "Database: tradex_test_db"
echo "Starting automated tests..."

echo "========================================"

exec mvn clean test "$@"