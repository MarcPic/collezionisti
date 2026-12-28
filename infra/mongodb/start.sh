#!/bin/bash
# Avvia MongoDB come replica set con autenticazione.
set -euo pipefail

# Con l'autenticazione attiva, un replica set richiede una chiave condivisa tra i nodi.
# Il nodo è uno solo, quindi basta generarne una nuova a ogni avvio.
KEY_FILE=/tmp/mongodb-keyfile
rm -f "$KEY_FILE"
head -c 256 /dev/urandom | base64 > "$KEY_FILE"
chmod 400 "$KEY_FILE"
chown mongodb:mongodb "$KEY_FILE"

# Prosegue con l'avvio normale dell'immagine ufficiale, che al primo avvio crea l'utente root.
exec docker-entrypoint.sh mongod --replSet rs0 --keyFile "$KEY_FILE" --bind_ip_all
