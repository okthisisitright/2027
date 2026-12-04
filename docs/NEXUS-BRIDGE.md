# Nexus Bridge v1

2027 queues sealed rewards in the same SQLite transaction as the action that earns or buys them. The app uses one stable event ID per earning action. The outbox persists across process restarts. WorkManager tries local delivery after new grants and configuration changes, on manual retry, and approximately every six hours when Android permits background work.

## Relis receiver

Expose an exported ContentProvider with authority `com.nexusbridge.relis.v1` and accept calls to `accept_nexus_event`. The sender verifies the provider package and its current signing certificate against the package name and SHA-256 fingerprint entered in 2027 Settings. Pin the 2027 package and signing certificate at the receiver as well. Validate `callingPackage`, the Binder calling UID and the package manager’s current signing certificate inside `call`. A shared signing identity can also enforce a signature-level permission when both apps are distributed together. Limit the accepted endpoint to this method and return an error for selection/query/insert operations.

The request places UTF-8 JSON in the `nexus.payload` Bundle string. The message contains no photos, notes, or personal progress records.

```json
{
  "version": 1,
  "type": "collectible.sealed.granted",
  "id": "3e0f325b-f669-4bc4-8f83-81b8cd3a2fc9",
  "source": "2027",
  "destination": "relis",
  "occurredAt": "2027-08-15T17:42:00Z",
  "reason": "DAILY",
  "collectible": "relis.sealed.standard"
}
```

Reasons are `DAILY`, `WEEKLY`, `MILESTONE`, and `SHOP`. Treat the ID as the idempotency key. Validate version, type, destination, ID, reason and collectible identifier. In one Relis database transaction, insert the ID into a unique receipt table and add the sealed collectible to inventory only on first insert. Return two strings after commit.

- `nexus.ack.id` holds the original ID.
- `nexus.ack.status` is `STORED` or `ALREADY_STORED`.

2027 marks delivery confirmed only for a matching ID and valid status. Unexpected identities, unavailable providers, and transport failures leave the event pending for the next delivery attempt. Both apps use independent databases. Treat the pinned certificate as deployment configuration, including after intentional certificate rotation.

## Simulation

Open Rewards → Relis → Simulate receipt on a pending pack. The first call stores a local receipt. Subsequent calls return the stored ID as a duplicate. Simulation leaves the real delivery pending. A real Relis build and trusted certificate are needed for cross-app verification.
