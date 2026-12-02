#!/bin/bash
echo "Testing MySQL connection..."
mysql -u root -p -e "USE aeroconnect; SELECT COUNT(*) FROM users;" 2>&1
echo "Exit code: $?"
