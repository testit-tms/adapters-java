FLOOR=$(grep -o 'SYNC_STORAGE_VERSION = "[^"]*"' testit-java-commons/src/main/java/ru/testit/syncstorage/SyncStorageRunner.java | cut -d'"' -f2)
export SYNC_STORAGE_VERSION=$(bash .github/scripts/resolve-sync-storage-version.sh "$FLOOR" | tr -d '\r' | tail -n1)
