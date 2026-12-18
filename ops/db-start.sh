#!/usr/bin/env bash
set -eu
install -m 0600 -o postgres -g postgres /tls/server.key /run/server.key
exec docker-entrypoint.sh postgres -c ssl=on -c ssl_cert_file=/tls/server.crt -c ssl_key_file=/run/server.key \
  -c log_min_error_statement=panic -c log_parameter_max_length_on_error=0 -c log_error_verbosity=terse
