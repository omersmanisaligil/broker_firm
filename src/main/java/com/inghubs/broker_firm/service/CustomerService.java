package com.inghubs.broker_firm.service;

import com.inghubs.broker_firm.dto.UserDTO;
import com.inghubs.broker_firm.entity.Asset;
import com.inghubs.broker_firm.entity.User;
import com.inghubs.broker_firm.enums.ROLE;
import com.inghubs.broker_firm.enums.TransactionType;
import com.inghubs.broker_firm.exception.BadRequestException;
import com.inghubs.broker_firm.exception.ResourceNotFoundException;
import com.inghubs.broker_firm.repository.AssetRepository;
import com.inghubs.broker_firm.repository.UserRepository;
import com.inghubs.broker_firm.request.CreateCustomerRequest;
import com.inghubs.broker_firm.request.AssetTransactionRequest;
import com.inghubs.broker_firm.util.Constants;
import jakarta.validation.Valid;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.inghubs.broker_firm.enums.TransactionType.DEPOSIT;

@Service
@Validated
public class CustomerService {

    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final BCryptPasswordEncoder bCryptPasswordEncoder;

    public CustomerService(
        UserRepository userRepository,
        ModelMapper modelMapper,
        BCryptPasswordEncoder bCryptPasswordEncoder
    ){
        this.userRepository = userRepository;
        this.modelMapper = modelMapper;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
    }

    public List<UserDTO> getAllCustomers(){
        List<User> users = userRepository.findAllCustomers();
        return users.stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public UserDTO getOneById(UUID id){
        User user = userRepository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("Customer with id " + id + " does not exist"));
        return convertToDTO(user);
    }

    public UserDTO createCustomer(@Valid CreateCustomerRequest customerRequest) throws BadRequestException {
        if (userRepository.findByUsername(customerRequest.getUsername()).isPresent()){
           throw new BadRequestException("User with username " + customerRequest.getUsername() +
               " already exists, please choose another username.");
        }
        User user = new User();
        user.setUsername(customerRequest.getUsername());
        user.setPassword(bCryptPasswordEncoder.encode(customerRequest.getPassword()));
        user.setRole(ROLE.CUSTOMER);

        User userEntity = userRepository.save(user);

        return convertToDTO(userRepository.save(userEntity));
    }

    @Transactional
    public UserDTO depositOrWithdraw(@PathVariable UUID id, @RequestBody @Valid AssetTransactionRequest request){
        String assetName = request.getAssetName();
        Double amount = request.getAmount();

        if (!Constants.TRY.equals(assetName)){
            throw new BadRequestException("Only TRY can be deposited into a customer's balance, " +
                assetName + " is not a valid option to deposit.");
        }

        User user = userRepository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("Customer with id " + id + " does not exist"));

        List<Asset> customerAssets = user.getAssets();
        Asset existingTRYAsset = Optional.ofNullable(customerAssets)
            .flatMap(list -> list.stream()
                .filter(a -> Constants.TRY.equals(a.getName()))
                .findFirst())
            .orElse(null);

        processAssetTransaction(existingTRYAsset, amount, user, request.getTransactionType());

        User savedUser = userRepository.save(user);
        return convertToDTO(savedUser);
    }

    public void deleteById(UUID id) throws BadRequestException {
        if (!userRepository.existsById(id)){
            throw new ResourceNotFoundException("Customer with id " + id + " does not exist");
        }
        userRepository.deleteById(id);
    }

    private void processAssetTransaction(Asset existingTRYAsset, Double amount,User user, TransactionType transactionType){
        switch(transactionType){
            case DEPOSIT:
                //if the customer has no TRY assets yet, then create one and save it
                if (existingTRYAsset == null){
                    Asset newTRYAsset = new Asset(Constants.TRY, amount,amount,user);

                    if (user.getAssets() == null){
                        List<Asset> newAssetList = List.of(newTRYAsset);
                        user.setAssets(newAssetList);
                    } else {
                        user.getAssets().add(newTRYAsset);
                    }
                } else {
                    Double currentUsableSize = existingTRYAsset.getUsableSize();
                    Double currentSize = existingTRYAsset.getSize();
                    existingTRYAsset.setUsableSize(currentUsableSize + amount);
                    existingTRYAsset.setSize(currentSize + amount);
                }
                break;
            case WITHDRAW:
                if (existingTRYAsset == null){
                    throw new BadRequestException("There's no TRY balance for the customer with id " + user.getId());
                } else if(existingTRYAsset.getUsableSize() < amount){
                    throw new BadRequestException("There's not enough usable balance to withdraw " + amount + " "
                        + existingTRYAsset.getName() + " from this customer's asset. customer id: " + user.getId() + " "
                        + " usable balance " + existingTRYAsset.getUsableSize());
                } else {
                    // withdraw the money since we got the validations out of the way
                    existingTRYAsset.setUsableSize(existingTRYAsset.getUsableSize() - amount);
                    existingTRYAsset.setSize(existingTRYAsset.getSize() - amount);
                }
                break;
            default:
                throw new BadRequestException("Unknown transaction type");
        }
    }

    public UserDTO convertToDTO(User user) {
        UserDTO userDTO = modelMapper.map(user, UserDTO.class);
        return userDTO;
    }

    public User convertToEntity(UserDTO userDTO) {
        User userEntity = modelMapper.map(userDTO, User.class);
        return userEntity;
    }

}
