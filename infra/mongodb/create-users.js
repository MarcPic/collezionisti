// Crea l'utente con cui il servizio Catalogo entra in MongoDB.
// Si può rilanciare senza danni: se l'utente esiste già, ne aggiorna password e permessi.
const admin = connect("mongodb://localhost:27017/admin?directConnection=true");
admin.auth(process.env.MONGO_INITDB_ROOT_USERNAME, process.env.MONGO_INITDB_ROOT_PASSWORD);

const catalog = admin.getSiblingDB("catalog");
const access = {
  pwd: process.env.MONGO_CATALOG_PASSWORD,
  roles: [{ role: "readWrite", db: "catalog" }],
};

if (catalog.getUser("catalog")) {
  catalog.updateUser("catalog", access);
  print("Utente catalog aggiornato");
} else {
  catalog.createUser({ user: "catalog", ...access });
  print("Utente catalog creato");
}
