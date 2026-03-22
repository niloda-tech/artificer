# Feature: Pet intake agent asks relevant questions

> The pet intake agent collects a pet's name, species, breed, color,
> and age through a conversational question-and-answer flow.

---

### ✅ Agent asks for all required pet fields

**GIVEN** the intake process has started with no pet information  
**WHEN** the agent begins the intake  
**THEN** the agent asks for the pet's name  
**AND** the agent asks for the pet's species  
**AND** the agent asks for the pet's breed  
**AND** the agent asks for the pet's color  
**AND** the agent asks for the pet's age  

---

### ✅ Agent personalizes questions using known pet details

**GIVEN** the pet's name is `"Buddy"`  
**WHEN** the agent asks for the pet's breed  
**THEN** the question references `"Buddy"` by name  

---

### ✅ Agent collects all fields and produces a complete pet record

**GIVEN** the intake process has started  
**WHEN** the user provides name `"Luna"`, species `"Cat"`, breed `"Siamese"`, color `"White"`, and age `3`  
**THEN** a complete pet record is produced with all provided values
