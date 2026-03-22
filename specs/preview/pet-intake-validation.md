# Feature: Pet intake agent validates user responses

> The agent validates each response and asks clarifying questions
> when the response is invalid.

---

### ✅ Agent accepts a valid pet name

**GIVEN** the agent has asked for the pet's name  
**WHEN** the user responds with `"Max"`  
**THEN** the name `"Max"` is recorded  

---

### ❌ Agent rejects a blank pet name

**GIVEN** the agent has asked for the pet's name  
**WHEN** the user responds with `""`  
**THEN** the agent asks a clarifying question about the name  

---

### ✅ Agent accepts a valid species from the allowed list

**GIVEN** the agent has asked for the pet's species  
**WHEN** the user responds with `"Dog"`  
**THEN** the species `"Dog"` is recorded  

---

### ❌ Agent rejects an invalid species

**GIVEN** the agent has asked for the pet's species  
**WHEN** the user responds with `"Dragon"`  
**THEN** the agent asks a clarifying question about the species  

---

### ✅ Agent accepts a plausible breed for the species

**GIVEN** the pet's species is `"Dog"`  
**AND** the agent has asked for the pet's breed  
**WHEN** the user responds with `"Golden Retriever"`  
**THEN** the breed `"Golden Retriever"` is recorded  

---

### ❌ Agent rejects an implausible breed

**GIVEN** the pet's species is `"Dog"`  
**AND** the agent has asked for the pet's breed  
**WHEN** the user responds with `"1234"`  
**THEN** the agent asks a clarifying question about the breed  

---

### ✅ Agent accepts a valid color from the allowed list

**GIVEN** the agent has asked for the pet's color  
**WHEN** the user responds with `"Black"`  
**THEN** the color `"Black"` is recorded  

---

### ❌ Agent rejects an invalid color

**GIVEN** the agent has asked for the pet's color  
**WHEN** the user responds with `"Plaid"`  
**THEN** the agent asks a clarifying question about the color  

---

### ✅ Agent accepts a valid age

**GIVEN** the agent has asked for the pet's age  
**WHEN** the user responds with `"5"`  
**THEN** the age `5` is recorded  

---

### ❌ Agent rejects a negative age

**GIVEN** the agent has asked for the pet's age  
**WHEN** the user responds with `"-3"`  
**THEN** the agent asks a clarifying question about the age  

---

### ❌ Agent rejects a non-numeric age

**GIVEN** the agent has asked for the pet's age  
**WHEN** the user responds with `"old"`  
**THEN** the agent asks a clarifying question about the age
