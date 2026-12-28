// Il container è "healthy" quando il nodo accetta scritture, cioè è il primario del replica set.
// Al primo avvio il replica set non esiste ancora: lo crea questo script.
const NOT_YET_INITIALIZED = 94;

const admin = connect("mongodb://localhost:27017/admin?directConnection=true");
admin.auth(process.env.MONGO_INITDB_ROOT_USERNAME, process.env.MONGO_INITDB_ROOT_PASSWORD);

try {
  admin.adminCommand({ replSetGetStatus: 1 });
} catch (error) {
  if (error.code !== NOT_YET_INITIALIZED) {
    throw error;
  }
  admin.adminCommand({
    replSetInitiate: { _id: "rs0", members: [{ _id: 0, host: "mongodb:27017" }] },
  });
}

quit(admin.hello().isWritablePrimary ? 0 : 1);
