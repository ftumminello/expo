// Copyright 2015-present 650 Industries. All rights reserved.

import EXUpdates
import XCTest
@testable import Expo_Go

final class StoredSessionCleanupTests: XCTestCase {
  private let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)

  override func setUpWithError() throws {
    try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
  }

  override func tearDownWithError() throws {
    try FileManager.default.removeItem(at: directory)
  }

  func testRemovesTheSessionFromTheDatabaseFile() throws {
    let database = UpdatesDatabase()
    let headers = try database.databaseQueue.sync {
      try database.openDatabase(inDirectory: directory, logger: UpdatesLogger())
      try insert("{\"Expo-Session\":\"stored-secret\"}", id: "first", into: database)
      try insert("{\"expo-channel-name\":\"main\"}", id: "second", into: database)
      StoredSessionCleanup.run(on: database)
      return try database.execute(sql: "SELECT headers FROM updates ORDER BY scope_key;", withArgs: nil).map { $0["headers"] as? String }
    }
    database.closeDatabase()

    XCTAssertEqual(headers, [nil, "{\"expo-channel-name\":\"main\"}"])
    for file in try FileManager.default.contentsOfDirectory(at: directory, includingPropertiesForKeys: nil) {
      XCTAssertNil(try Data(contentsOf: file).range(of: Data("stored-secret".utf8)), file.lastPathComponent)
    }
  }

  private func insert(_ headers: String, id: String, into database: UpdatesDatabase) throws {
    _ = try database.execute(
      sql: """
        INSERT INTO "updates" ("id", "scope_key", "commit_time", "runtime_version", "manifest", "status", "keep", "last_accessed", "headers")
        VALUES (?1, ?1, 0, '1', '{}', 0, 0, 0, ?2);
      """,
      withArgs: [id, headers]
    )
  }
}
