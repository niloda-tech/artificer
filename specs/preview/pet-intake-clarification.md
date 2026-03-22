# Feature: Pet intake agent handles clarification

> When a user gives an invalid response, the agent rephrases the
> question to help the user provide a valid answer. After repeated
> failures, the field is marked unresolvable.

---

### 🔄 Agent clarifies after first invalid response

**GIVEN** the agent has asked for the pet's species  
**WHEN** the user responds with an invalid value  
**THEN** the agent rephrases the question to clarify expectations  

---

### ❌ Agent gives up after repeated invalid responses

**GIVEN** the agent has asked for a field  
**AND** the user has given `3` consecutive invalid responses  
**WHEN** the agent evaluates the field  
**THEN** the field is marked as unresolvable  

---

### 🔄 Agent accepts a valid response after clarification

**GIVEN** the agent has asked a clarifying question about the species  
**WHEN** the user responds with `"Cat"`  
**THEN** the species `"Cat"` is recorded
