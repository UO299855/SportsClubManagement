package ips.clubmanagement.factory;

import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.ServiceFactoryImpl;
import ips.clubmanagement.persistence.PersistenceFactory;
import ips.clubmanagement.persistence.PersistenceFactoryImpl;

public class Factories {
    public static final ServiceFactory service = new ServiceFactoryImpl();

    public static final PersistenceFactory persistence = new PersistenceFactoryImpl();

    private Factories(){

    }
}
