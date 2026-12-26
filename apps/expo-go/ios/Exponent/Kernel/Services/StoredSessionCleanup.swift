// Copyright 2015-present 650 Industries. All rights reserved.

import EXUpdates
import Foundation

// Earlier versions stored the session with the request headers of each update, and in the URL cache.
@objc(EXStoredSessionCleanup)
@objcMembers
final class StoredSessionCleanup: NSObject {
  static func run(on database: UpdatesDatabase) {
    do {
      let condition = "\"headers\" LIKE '%Expo-Session%'"
      guard try !database.execute(sql: "SELECT 1 FROM \"updates\" WHERE \(condition) LIMIT 1;", withArgs: nil).isEmpty else {
        return
      }
      _ = try database.execute(sql: "UPDATE \"updates\" SET \"headers\" = NULL WHERE \(condition);", withArgs: nil)
      // The old values stay in free pages until this runs.
      _ = try database.execute(sql: "VACUUM;", withArgs: nil)
      URLCache.shared.removeAllCachedResponses()
    } catch {
      print("Failed to remove stored sessions: \(error)")
    }
  }
}
