package com.hackohio.app;

import java.util.List;
import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


class PetData {
    private long userId;
    private String name;
    private double foodWeightPerServing;
    private int servingsPerDay;
    private List<String> foodNames;
    private String animal;
    private double animalWeight;
    private int age;
    private double targetWeight;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getFoodWeightPerServing() {
        return foodWeightPerServing;
    }

    public void setFoodWeightPerServing(double foodWeightPerServing) {
        this.foodWeightPerServing = foodWeightPerServing;
    }

    public int getServingsPerDay() {
        return servingsPerDay;
    }

    public void setServingsPerDay(int servingsPerDay) {
        this.servingsPerDay = servingsPerDay;
    }

    public String getAnimal() {
        return animal;
    }

    public void setAnimal(String animal) {
        this.animal = animal;
    }

    public double getAnimalWeight() {
        return animalWeight;
    }

    public void setAnimalWeight(double animalWeight) {
        this.animalWeight = animalWeight;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public double getTargetWeight() {
        return targetWeight;
    }

    public void setTargetWeight(double targetWeight) {
        this.targetWeight = targetWeight;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public List<String> getFoodNames() {
        return foodNames;
    }

    public void setFoodNames(List<String> foodNames) {
        this.foodNames = foodNames;
    }
}

@RestController
@RequestMapping("/api/v1/users/{userId}/pets")
public class PetController {

    private final PetFoodRepository petFoodRepository;
    private final PetRepository petRepository;
    private final UserRepository userRepository;

    // Inject the repository via constructor
    public PetController(PetRepository petRepository, UserRepository userRepository, PetFoodRepository petFoodRepository) {
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.petFoodRepository = petFoodRepository;
    }

    private List<PetFood> resolveFoods(Long userId, List<String> foodNames) {
        if(foodNames == null || foodNames.isEmpty()) {
            return new ArrayList<>();
        }
        return petFoodRepository.findByUserIdAndFoodNameIn(userId, foodNames);
    }

    private Pet findOwnedPet(Long userId, Long petId) {
        return petRepository.findById(petId)
                .filter(p -> p.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
    }

    @PostMapping
    public ResponseEntity<Pet> addPet(@PathVariable Long userId, @RequestBody PetData newPet) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        
        Pet createdPet = new Pet(newPet.getName(), newPet.getFoodWeightPerServing(), 
        newPet.getServingsPerDay(), newPet.getAnimal(), newPet.getAnimalWeight(), newPet.getAge(), newPet.getTargetWeight());

        createdPet.setUser(user);
        createdPet.setFoodTypes(resolveFoods(userId, newPet.getFoodNames()));

        Pet savedPet = petRepository.save(createdPet);

        return ResponseEntity.ok(savedPet);
    }

    @PutMapping("/{petId}")
    @Transactional
    public ResponseEntity<Pet> updatePet(@PathVariable Long userId, @PathVariable Long petId, @RequestBody PetData updatedPet) {
        Pet pet = findOwnedPet(userId, petId);

        pet.setName(updatedPet.getName());
        pet.setFoodWeightPerServing(updatedPet.getFoodWeightPerServing());
        pet.setServingsPerDay(updatedPet.getServingsPerDay());
        pet.setAnimal(updatedPet.getAnimal());
        pet.setAnimalWeight(updatedPet.getAnimalWeight());
        pet.setAge(updatedPet.getAge());
        pet.setTargetWeight(updatedPet.getTargetWeight());
        pet.setFoodTypes(resolveFoods(userId, updatedPet.getFoodNames()));

        return ResponseEntity.ok(petRepository.save(pet));
    }

    @GetMapping
    public ResponseEntity<List<Pet>> getPets(@PathVariable Long userId) {
        return ResponseEntity.ok(petRepository.findByUserId(userId));
    }

    @PostMapping("/{petId}/feed")
    @Transactional
    public ResponseEntity<Pet> feedPet(@PathVariable Long userId, @PathVariable Long petId) {
        Pet pet = petRepository.findById(petId)
                  .filter(p -> p.getUser().getId().equals(userId))
                  .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));

        pet.meal();

        return ResponseEntity.ok(petRepository.save(pet));
    }

}
