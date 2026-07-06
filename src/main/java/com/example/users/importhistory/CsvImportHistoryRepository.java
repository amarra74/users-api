package com.example.users.importhistory;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface CsvImportHistoryRepository extends MongoRepository<CsvImportHistoryDocument, String> {
}
