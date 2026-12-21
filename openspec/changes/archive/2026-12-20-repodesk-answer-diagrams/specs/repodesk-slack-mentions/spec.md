## ADDED Requirements

### Requirement: A picture follows the answer in the same thread
After an answer with a diagram is posted and recorded, the agent SHALL upload the picture to the thread of the question, and nowhere else, with a text description that names every arrow. It SHALL try this once. When the drawing or the upload fails, the answer SHALL stay as it is, and the log SHALL hold a warning without any text of the answer.

#### Scenario: Upload
- **WHEN** an answer with a diagram is posted
- **THEN** one PNG with its description follows in the same thread

#### Scenario: Upload fails
- **WHEN** Slack refuses the upload, such as with `missing_scope`
- **THEN** the answer is in the thread, the ⏳ is gone, and the delivery counts as answered

#### Scenario: Answer not posted
- **WHEN** the answer itself cannot be posted
- **THEN** no picture is uploaded
