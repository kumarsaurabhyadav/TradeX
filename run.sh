#!/bin/bash

set -e

cd "$(dirname "$0")"

if [ ! -f .env ]; then
    echo "Error: .env file not found."
    exit 1
fi

set -a
source .env
set +a

echo "Starting TradeX Backend..."

exec mvn spring-boot:run


# for running server./Run.sh