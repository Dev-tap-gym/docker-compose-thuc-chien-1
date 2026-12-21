import axios from "axios"
import { ACCESS_TOKEN, API_BASE_URL } from "../../constants/Connect";

const BASE_URL = API_BASE_URL + "/"

class ContractService {

  addNewContract(formData) {
    return axios.post(BASE_URL + 'contract', formData,
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem(ACCESS_TOKEN)}`
        }
      }
    );

  }

  editContractInfo(id,formData) {
    return axios.put(BASE_URL + 'contract/'+ id, formData,
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem(ACCESS_TOKEN)}`
        }
      }
    );

  }
}
export default new ContractService();