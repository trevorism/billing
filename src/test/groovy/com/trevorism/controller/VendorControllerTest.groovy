package com.trevorism.controller

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.Vendor
import org.junit.jupiter.api.Test

class VendorControllerTest {

    @Test
    void testCreateAssignsDateCreated() {
        Vendor captured = null
        Repository<Vendor> repo = [create: { Vendor v -> captured = v; v.id = "1"; return v }] as Repository
        VendorController controller = new VendorController(repo)

        Vendor result = controller.create(new Vendor(name: "Globex", email: "ap@globex.com"), null)

        assert result.id == "1"
        assert captured.dateCreated != null
        assert captured.email == "ap@globex.com"
    }

    @Test
    void testListDelegatesToRepository() {
        Repository<Vendor> repo = [list: { -> [new Vendor(id: "1")] }] as Repository
        VendorController controller = new VendorController(repo)
        assert controller.list(null).size() == 1
    }

    @Test
    void testListByExternalIdFiltersInsteadOfListingEverything() {
        boolean listed = false
        SimpleFilter captured = null
        Repository<Vendor> repo = [
                list  : { -> listed = true; [new Vendor(id: "1"), new Vendor(id: "2")] },
                filter: { SimpleFilter f -> captured = f; [new Vendor(id: "2", externalId: "github:trevorism")] }
        ] as Repository
        VendorController controller = new VendorController(repo)

        List<Vendor> matches = controller.list("github:trevorism")

        assert !listed
        assert captured.field == "externalId"
        assert captured.value == "github:trevorism"
        assert matches.size() == 1
        assert matches.first().id == "2"
    }

    @Test
    void testCreateKeepsTheExternalIdItWasGiven() {
        Vendor captured = null
        Repository<Vendor> repo = [create: { Vendor v -> captured = v; v.id = "1"; return v }] as Repository
        VendorController controller = new VendorController(repo)

        controller.create(new Vendor(name: "Trevor", externalId: "github:trevorism"), null)

        assert captured.externalId == "github:trevorism"
    }

    @Test
    void testUpdateDelegatesToRepository() {
        Repository<Vendor> repo = [update: { String id, Vendor v -> v.id = id; return v }] as Repository
        VendorController controller = new VendorController(repo)
        assert controller.update("9", new Vendor(name: "Initech")).id == "9"
    }
}
